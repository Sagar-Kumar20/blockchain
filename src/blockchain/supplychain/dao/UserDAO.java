package blockchain.supplychain.dao;

import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.AuthenticationException;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.DatabaseExceptionMapper;
import blockchain.supplychain.exception.InvalidInputException;
import blockchain.supplychain.model.Admin;
import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.Person;
import blockchain.supplychain.model.Role;
import blockchain.supplychain.participant.ParticipantFactory;
import blockchain.supplychain.util.AppLogger;
import blockchain.supplychain.util.PasswordUtil;
import blockchain.supplychain.util.SignatureUtil;
import java.security.PrivateKey;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

public class UserDAO {

    private static final AppLogger LOG = AppLogger.getLogger(UserDAO.class);

    private static final String FIND_FOR_LOGIN = "SELECT * FROM users WHERE username = ? AND role = ?";
    private static final String USERNAME_EXISTS = "SELECT COUNT(*) FROM users WHERE username = ?";
    private static final String INSERT =
            "INSERT INTO users (username, password_hash, salt, role, full_name, company, location, email, phone, status, "
            + "public_key, encrypted_private_key, key_iv) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ?, ?)";
    private static final String FIND_PASSWORD = "SELECT password_hash, salt FROM users WHERE user_id = ?";
    private static final String UPDATE_PASSWORD = "UPDATE users SET password_hash = ?, salt = ? WHERE user_id = ?";
    private static final String FIND_KEYS = "SELECT public_key, encrypted_private_key, key_iv FROM users WHERE user_id = ?";
    private static final String UPDATE_KEYS =
            "UPDATE users SET public_key = ?, encrypted_private_key = ?, key_iv = ? WHERE user_id = ?";

    public static final class SigningCredentials {
        public final PrivateKey privateKey;
        public final String publicKeyBase64;

        public SigningCredentials(PrivateKey privateKey, String publicKeyBase64) {
            this.privateKey = privateKey;
            this.publicKeyBase64 = publicKeyBase64;
        }
    }

    private final DBConnection db = DBConnection.getInstance();

    public Person authenticate(String username, String password, Role role)
            throws DatabaseException, AuthenticationException {
        try (Connection con = db.getConnection()) {
            Person result;
            int userId;
            boolean needsUpgrade;

            try (PreparedStatement ps = con.prepareStatement(FIND_FOR_LOGIN)) {
                ps.setString(1, username);
                ps.setString(2, role.name());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        LOG.warn("auth.failed", "Authentication failed", Map.of("username", username, "role", role.name()));
                        throw new AuthenticationException("Invalid username, password or role.");
                    }
                    String storedHash = rs.getString("password_hash");
                    String salt = rs.getString("salt");
                    if (!PasswordUtil.verify(password, salt, storedHash)) {
                        LOG.warn("auth.failed", "Authentication failed", Map.of("username", username, "role", role.name()));
                        throw new AuthenticationException("Invalid username, password or role.");
                    }
                    userId = rs.getInt("user_id");
                    needsUpgrade = PasswordUtil.isLegacyHash(storedHash);
                    String name = rs.getString("full_name");
                    if (role == Role.ADMIN) {
                        result = new Admin(userId, username, name);
                    } else {
                        ParticipantStatus status = ParticipantStatus.valueOf(rs.getString("status"));
                        if (status == ParticipantStatus.PENDING) {
                            throw new AuthenticationException("Your registration is waiting for admin approval.");
                        }
                        if (status == ParticipantStatus.BLOCKED) {
                            throw new AuthenticationException("Your account has been blocked by the network admin.");
                        }
                        result = ParticipantFactory.create(role, userId, username, name, rs.getString("company"),
                                rs.getString("location"), rs.getString("email"), rs.getString("phone"), status);
                    }
                }
            }

            if (needsUpgrade) {
                String newSalt = PasswordUtil.generateSalt();
                try (PreparedStatement up = con.prepareStatement(UPDATE_PASSWORD)) {
                    up.setString(1, PasswordUtil.hash(password, newSalt));
                    up.setString(2, newSalt);
                    up.setInt(3, userId);
                    up.executeUpdate();
                }
                LOG.info("auth.password.upgraded", "Upgraded legacy password hash to PBKDF2", Map.of("userId", userId));
            }
            LOG.info("auth.success", "User authenticated", Map.of("userId", userId, "role", role.name()));
            return result;
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("UserDAO.authenticate", e);
        }
    }

    public boolean usernameExists(String username) throws DatabaseException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(USERNAME_EXISTS)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("UserDAO.usernameExists", e);
        }
    }

    public int registerParticipant(Role role, String username, String password, String fullName, String company,
                                   String location, String email, String phone)
            throws DatabaseException, InvalidInputException {
        if (!role.isParticipant()) {
            throw new InvalidInputException("Only Manufacturer, Distributor or Retailer can register.");
        }
        if (usernameExists(username)) {
            throw new InvalidInputException("Username '" + username + "' is already taken.");
        }
        String salt = PasswordUtil.generateSalt();
        SignatureUtil.EncryptedKeyMaterial keys = SignatureUtil.generateAndEncryptKeyPair();

        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, PasswordUtil.hash(password, salt));
            ps.setString(3, salt);
            ps.setString(4, role.name());
            ps.setString(5, fullName);
            ps.setString(6, company);
            ps.setString(7, location);
            ps.setString(8, email);
            ps.setString(9, phone);
            ps.setString(10, keys.publicKeyBase64);
            ps.setString(11, keys.encryptedPrivateKeyBase64);
            ps.setString(12, keys.ivBase64);
            ps.executeUpdate();
            try (ResultSet keysRs = ps.getGeneratedKeys()) {
                if (keysRs.next()) {
                    int id = keysRs.getInt(1);
                    LOG.info("user.registered", "Participant registered with ECDSA key pair",
                            Map.of("userId", id, "role", role.name()));
                    return id;
                }
                throw new DatabaseException("No user id was generated.");
            }
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("UserDAO.registerParticipant", e);
        }
    }

    public SigningCredentials loadOrCreateSigningCredentials(Connection con, int userId) throws SQLException {
        String pub = null, encPriv = null, iv = null;
        try (PreparedStatement ps = con.prepareStatement(FIND_KEYS)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("User not found for signing: " + userId);
                }
                pub = rs.getString("public_key");
                encPriv = rs.getString("encrypted_private_key");
                iv = rs.getString("key_iv");
            }
        }
        if (pub == null || pub.isBlank() || encPriv == null || encPriv.isBlank() || iv == null || iv.isBlank()) {
            SignatureUtil.EncryptedKeyMaterial mat = SignatureUtil.generateAndEncryptKeyPair();
            try (PreparedStatement up = con.prepareStatement(UPDATE_KEYS)) {
                up.setString(1, mat.publicKeyBase64);
                up.setString(2, mat.encryptedPrivateKeyBase64);
                up.setString(3, mat.ivBase64);
                up.setInt(4, userId);
                up.executeUpdate();
            }
            pub = mat.publicKeyBase64;
            encPriv = mat.encryptedPrivateKeyBase64;
            iv = mat.ivBase64;
        }
        PrivateKey priv = SignatureUtil.decryptPrivateKey(encPriv, iv);
        return new SigningCredentials(priv, pub);
    }

    public void changePassword(int userId, String oldPassword, String newPassword)
            throws DatabaseException, AuthenticationException {
        try (Connection con = db.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(FIND_PASSWORD)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !PasswordUtil.verify(oldPassword, rs.getString("salt"), rs.getString("password_hash"))) {
                        throw new AuthenticationException("Current password is incorrect.");
                    }
                }
            }
            String salt = PasswordUtil.generateSalt();
            try (PreparedStatement ps = con.prepareStatement(UPDATE_PASSWORD)) {
                ps.setString(1, PasswordUtil.hash(newPassword, salt));
                ps.setString(2, salt);
                ps.setInt(3, userId);
                ps.executeUpdate();
            }
            LOG.info("user.password.changed", "User password updated", Map.of("userId", userId));
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("UserDAO.changePassword", e);
        }
    }
}
