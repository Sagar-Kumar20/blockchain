package blockchain.supplychain.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * SHA-256 hashing.
 *
 * A MessageDigest object is NOT thread-safe, but mining uses many threads at
 * once. ThreadLocal gives EVERY thread its own MessageDigest, so threads never
 * share one and no locking is needed.
 */
public final class HashUtil {

    private static final ThreadLocal<MessageDigest> DIGEST = ThreadLocal.withInitial(() -> {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    });

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private HashUtil() {
    }

    /** Returns the SHA-256 hash of the text as 64 hexadecimal characters. */
    public static String sha256(String text) {
        byte[] bytes = DIGEST.get().digest(text.getBytes(StandardCharsets.UTF_8));
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }

    /** "0000a3f9...c41b" style short form for tables. */
    public static String shortHash(String hash) {
        if (hash == null || hash.length() < 16) {
            return hash;
        }
        return hash.substring(0, 8) + "..." + hash.substring(hash.length() - 4);
    }
}
