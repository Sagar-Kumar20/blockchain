package blockchain.supplychain.util;

import blockchain.supplychain.exception.DatabaseErrorCode;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.DatabaseExceptionMapper;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SecurityAndErrorHandlingTest {

    @Test
    void pbkdf2HashingAndLegacyVerificationWork() {
        String salt = PasswordUtil.generateSalt();
        String hashed = PasswordUtil.hash("StrongPass123", salt);

        assertFalse(PasswordUtil.isLegacyHash(hashed));
        assertTrue(PasswordUtil.verify("StrongPass123", salt, hashed));
        assertFalse(PasswordUtil.verify("WrongPass123", salt, hashed));

        String legacy = HashUtil.sha256(salt + "Legacy123");
        assertTrue(PasswordUtil.isLegacyHash(legacy));
        assertTrue(PasswordUtil.verify("Legacy123", salt, legacy));
    }

    @Test
    void ecdsaKeyWrappingAndSignatureVerificationWork() {
        KeyPair kp = SignatureUtil.generateKeyPair();
        String secret = "SuperSecretMasterKeyForTesting1234";
        SignatureUtil.EncryptedKeyMaterial mat = SignatureUtil.encryptKeyPair(kp, secret);
        PrivateKey restored = SignatureUtil.decryptPrivateKey(mat.encryptedPrivateKeyBase64, mat.ivBase64, secret);

        String sig = SignatureUtil.sign("PRD-26-00001|SHIPPED", restored);
        assertTrue(SignatureUtil.verify("PRD-26-00001|SHIPPED", sig, mat.publicKeyBase64));
        assertFalse(SignatureUtil.verify("PRD-26-00001|TAMPERED", sig, mat.publicKeyBase64));
    }

    @Test
    void databaseExceptionMapperClassifiesSqlErrorsConsistently() {
        DatabaseException dup = DatabaseExceptionMapper.translate("UserDAO.register",
                new SQLException("Duplicate entry", "23000", 1062));
        assertEquals(DatabaseErrorCode.DUPLICATE_ENTRY, dup.getErrorCode());

        DatabaseException lock = DatabaseExceptionMapper.translate("BlockchainService.ship",
                new SQLException("Deadlock found", "40001", 1213));
        assertEquals(DatabaseErrorCode.DEADLOCK_OR_LOCK_TIMEOUT, lock.getErrorCode());

        DatabaseException conn = DatabaseExceptionMapper.translate("DBConnection.getConnection",
                new SQLException("Communications link failure", "08S01", 0));
        assertEquals(DatabaseErrorCode.CONNECTION_FAILED, conn.getErrorCode());
    }
}
