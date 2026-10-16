package blockchain.supplychain.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Passwords are never stored as plain text.
 * A random salt is created for every user and SHA-256(salt + password) is
 * stored. At login the typed password is hashed the same way and compared.
 */
public final class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    public static String generateSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        StringBuilder sb = new StringBuilder();
        for (byte b : salt) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public static String hash(String password, String salt) {
        return HashUtil.sha256(salt + password);
    }

    /** Constant-time comparison, so the time taken does not leak information. */
    public static boolean verify(String password, String salt, String expectedHash) {
        return MessageDigest.isEqual(hash(password, salt).getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }
}
