package blockchain.supplychain.util;

import blockchain.supplychain.config.AppConfig;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public final class SignatureUtil {

    private static final String KEY_ALGO = "EC";
    private static final String EC_CURVE = "secp256r1";
    private static final String SIGN_ALGO = "SHA256withECDSA";
    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;
    private static final byte[] KEY_DERIVATION_SALT = "ChainTrack-ECDSA-KeyWrap-v1".getBytes(StandardCharsets.UTF_8);
    private static final SecureRandom RANDOM = new SecureRandom();

    private SignatureUtil() {
    }

    public static final class EncryptedKeyMaterial {
        public final String publicKeyBase64;
        public final String encryptedPrivateKeyBase64;
        public final String ivBase64;

        public EncryptedKeyMaterial(String publicKeyBase64, String encryptedPrivateKeyBase64, String ivBase64) {
            this.publicKeyBase64 = publicKeyBase64;
            this.encryptedPrivateKeyBase64 = encryptedPrivateKeyBase64;
            this.ivBase64 = ivBase64;
        }
    }

    public static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance(KEY_ALGO);
            kpg.initialize(new ECGenParameterSpec(EC_CURVE), RANDOM);
            return kpg.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to generate ECDSA key pair", e);
        }
    }

    public static String encodePublicKey(PublicKey publicKey) {
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    public static PublicKey decodePublicKey(String base64PublicKey) throws GeneralSecurityException {
        byte[] bytes = Base64.getDecoder().decode(base64PublicKey);
        return KeyFactory.getInstance(KEY_ALGO).generatePublic(new X509EncodedKeySpec(bytes));
    }

    public static String sign(String data, PrivateKey privateKey) {
        try {
            Signature sig = Signature.getInstance(SIGN_ALGO);
            sig.initSign(privateKey, RANDOM);
            sig.update(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(sig.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to sign transaction payload", e);
        }
    }

    public static boolean verify(String data, String signatureBase64, String publicKeyBase64) {
        if (data == null || signatureBase64 == null || signatureBase64.isBlank()
                || publicKeyBase64 == null || publicKeyBase64.isBlank()) {
            return false;
        }
        try {
            PublicKey pub = decodePublicKey(publicKeyBase64);
            Signature sig = Signature.getInstance(SIGN_ALGO);
            sig.initVerify(pub);
            sig.update(data.getBytes(StandardCharsets.UTF_8));
            return sig.verify(Base64.getDecoder().decode(signatureBase64));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    public static EncryptedKeyMaterial generateAndEncryptKeyPair() {
        return encryptKeyPair(generateKeyPair(), requireMasterSecret());
    }

    public static EncryptedKeyMaterial encryptKeyPair(KeyPair kp, String masterSecret) {
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.ENCRYPT_MODE, deriveAesKey(masterSecret), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(kp.getPrivate().getEncoded());
            return new EncryptedKeyMaterial(
                    encodePublicKey(kp.getPublic()),
                    Base64.getEncoder().encodeToString(ciphertext),
                    Base64.getEncoder().encodeToString(iv)
            );
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt private key", e);
        }
    }

    public static PrivateKey decryptPrivateKey(String encryptedPrivateKeyBase64, String ivBase64) {
        return decryptPrivateKey(encryptedPrivateKeyBase64, ivBase64, requireMasterSecret());
    }

    public static PrivateKey decryptPrivateKey(String encryptedPrivateKeyBase64, String ivBase64, String masterSecret) {
        try {
            byte[] iv = Base64.getDecoder().decode(ivBase64);
            byte[] ciphertext = Base64.getDecoder().decode(encryptedPrivateKeyBase64);
            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.DECRYPT_MODE, deriveAesKey(masterSecret), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] pkcs8 = cipher.doFinal(ciphertext);
            return KeyFactory.getInstance(KEY_ALGO).generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to decrypt participant private key", e);
        }
    }

    private static SecretKey deriveAesKey(String masterSecret) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(masterSecret.toCharArray(), KEY_DERIVATION_SALT, 65_536, 256);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return new SecretKeySpec(skf.generateSecret(spec).getEncoded(), "AES");
        } finally {
            spec.clearPassword();
        }
    }

    private static String requireMasterSecret() {
        String secret = AppConfig.getKeyEncryptionSecret();
        if (secret == null || secret.length() < 16) {
            throw new IllegalStateException(
                    "CHAINTRACK_KEY_SECRET must be set (min 16 characters) to protect participant signing keys.");
        }
        return secret;
    }
}
