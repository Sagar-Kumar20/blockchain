package blockchain.supplychain.blockchain;

import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import blockchain.supplychain.util.SignatureUtil;
import java.security.KeyPair;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChainValidatorTest {

    private List<Block> buildValidSignedChain() throws Exception {
        KeyPair kp = SignatureUtil.generateKeyPair();
        String pub = SignatureUtil.encodePublicKey(kp.getPublic());

        Block b0 = ParallelMiner.mine(0, 1000L, Block.GENESIS_PREVIOUS_HASH,
                new SupplyChainTransaction(null, TransactionType.GENESIS, null, "SYS", null, "NET", "Origin", "Init"), 2);

        SupplyChainTransaction tx1 = new SupplyChainTransaction(
                "PRD-26-00001", TransactionType.CREATED, 1, "Mfg", 1, "Mfg", "Delhi", "Init")
                .signedBy(kp.getPrivate(), pub);
        Block b1 = ParallelMiner.mine(1, 2000L, b0.getHash(), tx1, 2);

        SupplyChainTransaction tx2 = new SupplyChainTransaction(
                "PRD-26-00001", TransactionType.SHIPPED, 1, "Mfg", 2, "Dist", "Delhi", "Truck 1")
                .signedBy(kp.getPrivate(), pub);
        Block b2 = ParallelMiner.mine(2, 3000L, b1.getHash(), tx2, 2);

        return List.of(b0, b1, b2);
    }

    @Test
    void validSignedChainPassesAllChecks() throws Exception {
        ValidationReport report = ChainValidator.validate(buildValidSignedChain());
        assertTrue(report.isValid());
        assertEquals(3, report.getBlocksChecked());
        assertEquals(-1, report.getFirstInvalidBlock());
    }

    @Test
    void detectsTamperedTransactionPayloadAndInvalidSignature() throws Exception {
        List<Block> chain = buildValidSignedChain();
        Block b1 = chain.get(1);
        SupplyChainTransaction altered = new SupplyChainTransaction(
                "PRD-26-00001", TransactionType.CREATED, 1, "Mfg", 1, "Mfg", "FakeCity", "Init",
                b1.getTransaction().getSignerPublicKey(), b1.getTransaction().getSignature());
        Block tamperedB1 = new Block(b1.getIndex(), b1.getTimestampMs(), b1.getPreviousHash(),
                b1.getDifficulty(), altered, b1.getNonce(), b1.getHash());

        ValidationReport report = ChainValidator.validate(List.of(chain.get(0), tamperedB1, chain.get(2)));
        assertFalse(report.isValid());
        assertEquals(1, report.getFirstInvalidBlock());
        assertTrue(report.getProblems().get(1).contains("DATA MODIFIED"));
        assertTrue(report.getProblems().get(1).contains("INVALID SIGNATURE"));
    }

    @Test
    void detectsBrokenLinkWhenHashRewritten() throws Exception {
        List<Block> chain = buildValidSignedChain();
        Block b1 = chain.get(1);
        Block rewrittenB1 = new Block(b1.getIndex(), b1.getTimestampMs(), b1.getPreviousHash(),
                b1.getDifficulty(), b1.getTransaction(), b1.getNonce(), "1234" + b1.getHash().substring(4));

        ValidationReport report = ChainValidator.validate(List.of(chain.get(0), rewrittenB1, chain.get(2)));
        assertFalse(report.isValid());
        assertTrue(report.getInvalidBlocks().contains(1));
        assertTrue(report.getInvalidBlocks().contains(2));
        assertTrue(report.getProblems().get(2).contains("CHAIN BROKEN"));
    }

    @Test
    void rejectsUnsignedNonGenesisTransaction() throws Exception {
        List<Block> chain = buildValidSignedChain();
        SupplyChainTransaction unsignedTx = new SupplyChainTransaction(
                "PRD-26-00002", TransactionType.CREATED, 1, "Mfg", 1, "Mfg", "Delhi", "Unsigned");
        Block unsignedB1 = ParallelMiner.mine(1, 2500L, chain.get(0).getHash(), unsignedTx, 2);

        ValidationReport report = ChainValidator.validate(List.of(chain.get(0), unsignedB1));
        assertFalse(report.isValid());
        assertTrue(report.getProblems().get(1).contains("MISSING SIGNATURE"));
    }
}
