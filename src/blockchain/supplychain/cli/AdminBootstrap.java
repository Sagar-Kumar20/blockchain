package blockchain.supplychain.cli;

import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.util.PasswordUtil;
import blockchain.supplychain.util.SignatureUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;

public final class AdminBootstrap {

    private static final String UPSERT_ADMIN =
            "INSERT INTO users (username, password_hash, salt, role, full_name, company, location, status, "
            + "public_key, encrypted_private_key, key_iv) "
            + "VALUES (?, ?, ?, 'ADMIN', 'Network Administrator', 'ChainTrack Network', 'Head Office', 'ACTIVE', ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE username = username";

    public static void main(String[] args) throws Exception {
        String user = System.getenv("CHAINTRACK_ADMIN_USER");
        String pass = System.getenv("CHAINTRACK_ADMIN_PASSWORD");
        if (user == null || user.isBlank() || pass == null || pass.length() < 8) {
            throw new IllegalArgumentException(
                    "Set CHAINTRACK_ADMIN_USER and CHAINTRACK_ADMIN_PASSWORD (min 8 chars) before running AdminBootstrap.");
        }
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash(pass, salt);
        SignatureUtil.EncryptedKeyMaterial keys = SignatureUtil.generateAndEncryptKeyPair();

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(UPSERT_ADMIN)) {
            ps.setString(1, user.trim());
            ps.setString(2, hash);
            ps.setString(3, salt);
            ps.setString(4, keys.publicKeyBase64);
            ps.setString(5, keys.encryptedPrivateKeyBase64);
            ps.setString(6, keys.ivBase64);
            int rows = ps.executeUpdate();
            System.out.println(rows == 1 ? "Admin account created." : "Admin account already exists; skipped.");
        }
    }
}
