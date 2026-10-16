package blockchain.supplychain.dao;

import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.AuthenticationException;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.InvalidInputException;
import blockchain.supplychain.model.Admin;
import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.Person;
import blockchain.supplychain.model.Role;
import blockchain.supplychain.participant.ParticipantFactory;
import blockchain.supplychain.util.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Login accounts: authentication, registration and password changes (users table). */
public class UserDAO {

    private static final String FIND_FOR_LOGIN = "SELECT * FROM users WHERE username = ? AND role = ?";
    private static final String USERNAME_EXISTS = "SELECT COUNT(*) FROM users WHERE username = ?";
    private static final String INSERT =
            "INSERT INTO users (username, password_hash, salt, role, full_name, company, location, email, phone, status) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
    private static final String FIND_PASSWORD = "SELECT password_hash, salt FROM users WHERE user_id = ?";
    private static final String UPDATE_PASSWORD = "UPDATE users SET password_hash = ?, salt = ? WHERE user_id = ?";

    private final DBConnection db = DBConnection.getInstance();

    /**
     * Returns an Admin, Manufacturer, Distributor or Retailer object, all as the
     * parent type Person (POLYMORPHISM). The same message is used for "no such
     * user" and "wrong password", so attackers cannot discover usernames.
     */
    public Person authenticate(String username, String password, Role role)
            throws DatabaseException, AuthenticationException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(FIND_FOR_LOGIN)) {
            ps.setString(1, username);
            ps.setString(2, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !PasswordUtil.verify(password, rs.getString("salt"), rs.getString("password_hash"))) {
                    throw new AuthenticationException("Invalid username, password or role.");
                }
                int id = rs.getInt("user_id");
                String name = rs.getString("full_name");
                if (role == Role.ADMIN) {
                    return new Admin(id, username, name);
                }
                ParticipantStatus status = ParticipantStatus.valueOf(rs.getString("status"));
                if (status == ParticipantStatus.PENDING) {
                    throw new AuthenticationException("Your registration is waiting for admin approval.");
                }
                if (status == ParticipantStatus.BLOCKED) {
                    throw new AuthenticationException("Your account has been blocked by the network admin.");
                }
                return ParticipantFactory.create(role, id, username, name, rs.getString("company"),
                        rs.getString("location"), rs.getString("email"), rs.getString("phone"), status);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Login failed: " + e.getMessage(), e);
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
            throw new DatabaseException("Could not check username: " + e.getMessage(), e);
        }
    }

    /** Registers a participant (status PENDING). Returns the new auto-generated user_id. */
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
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new DatabaseException("No user id was generated.");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not register: " + e.getMessage(), e);
        }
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
        } catch (SQLException e) {
            throw new DatabaseException("Could not change password: " + e.getMessage(), e);
        }
    }
}
