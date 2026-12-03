package blockchain.supplychain.blockchain;

import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import blockchain.supplychain.util.HashUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlockHashingTest {

    @Test
    void sha256IsDeterministicAnd64HexChars() {
        String h1 = HashUtil.sha256("chaintrack-test");
        String h2 = HashUtil.sha256("chaintrack-test");
        assertEquals(64, h1.length());
        assertEquals(h1, h2);
        assertNotEquals(h1, HashUtil.sha256("chaintrack-test-modified"));
    }

    @Test
    void blockHashChangesWhenAnyTransactionFieldChanges() {
        SupplyChainTransaction original = new SupplyChainTransaction(
                "PRD-26-00001", TransactionType.CREATED, 1, "Maker", 1, "Maker", "Pune", "Batch A");
        SupplyChainTransaction modified = new SupplyChainTransaction(
                "PRD-26-00001", TransactionType.CREATED, 1, "Maker", 1, "Maker", "Mumbai", "Batch A");

        Block b1 = new Block(1, 1700000000000L, "0000abc", 4, original, 42L, null);
        Block validBlock = new Block(1, 1700000000000L, "0000abc", 4, original, 42L, b1.calculateHash());
        Block tamperedBlock = new Block(1, 1700000000000L, "0000abc", 4, modified, 42L, validBlock.getHash());

        assertTrue(validBlock.isHashValid());
        assertFalse(tamperedBlock.isHashValid());
    }
}
