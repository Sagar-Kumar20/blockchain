package blockchain.supplychain.blockchain;

import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParallelMinerTest {

    @Test
    void minesBlockMatchingDefaultProofOfWorkDifficulty() throws Exception {
        SupplyChainTransaction tx = new SupplyChainTransaction(
                null, TransactionType.GENESIS, null, "SYSTEM", null, "NETWORK", "Origin", "Genesis");
        Block mined = ParallelMiner.mine(0, System.currentTimeMillis(), Block.GENESIS_PREVIOUS_HASH, tx);

        assertNotNull(mined.getHash());
        assertTrue(mined.isHashValid());
        assertTrue(mined.hasValidProofOfWork());
        assertTrue(mined.getHash().startsWith("0".repeat(ParallelMiner.DIFFICULTY)));
        assertNotNull(mined.getMiningResult());
        assertTrue(mined.getMiningResult().getAttempts() > 0);
    }
}
