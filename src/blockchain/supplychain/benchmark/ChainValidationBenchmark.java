package blockchain.supplychain.benchmark;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ChainValidator;
import blockchain.supplychain.blockchain.ParallelMiner;
import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.exception.MiningException;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import blockchain.supplychain.util.SignatureUtil;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.List;

public final class ChainValidationBenchmark {

    public static final class BenchmarkRow {
        public final int blockCount;
        public final double singleThreadMs;
        public final double multiThreadMs;
        public final int multiThreads;
        public final double blocksPerSecMulti;

        public BenchmarkRow(int blockCount, double singleThreadMs, double multiThreadMs, int multiThreads) {
            this.blockCount = blockCount;
            this.singleThreadMs = singleThreadMs;
            this.multiThreadMs = multiThreadMs;
            this.multiThreads = multiThreads;
            this.blocksPerSecMulti = multiThreadMs > 0 ? (blockCount * 1000.0 / multiThreadMs) : Double.POSITIVE_INFINITY;
        }
    }

    public static List<Block> generateSignedChain(int totalBlocks, int miningDifficulty) throws MiningException {
        KeyPair kp = SignatureUtil.generateKeyPair();
        String pubKey = SignatureUtil.encodePublicKey(kp.getPublic());
        List<Block> chain = new ArrayList<>(totalBlocks);

        SupplyChainTransaction genesisTx = new SupplyChainTransaction(
                null, TransactionType.GENESIS, null, "SYSTEM", null, "NETWORK", "Origin", "Genesis");
        Block prev = ParallelMiner.mine(0, System.currentTimeMillis(), Block.GENESIS_PREVIOUS_HASH, genesisTx, miningDifficulty);
        chain.add(prev);

        for (int i = 1; i < totalBlocks; i++) {
            String prodId = String.format("PRD-26-%05d", i);
            SupplyChainTransaction raw = new SupplyChainTransaction(
                    prodId, TransactionType.CREATED, 1, "Acme Mfg", 1, "Acme Mfg", "Plant A", "Block " + i);
            SupplyChainTransaction signed = raw.signedBy(kp.getPrivate(), pubKey);
            prev = ParallelMiner.mine(i, System.currentTimeMillis(), prev.getHash(), signed, miningDifficulty);
            chain.add(prev);
        }
        return chain;
    }

    public static BenchmarkRow runForSize(int blockCount, int miningDifficulty, int warmupRuns, int measuredRuns)
            throws MiningException {
        List<Block> chain = generateSignedChain(blockCount, miningDifficulty);
        int multiThreads = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));

        for (int i = 0; i < warmupRuns; i++) {
            ChainValidator.validate(chain, 1);
            ChainValidator.validate(chain, multiThreads);
        }

        long singleNs = 0;
        long multiNs = 0;
        for (int i = 0; i < measuredRuns; i++) {
            long t0 = System.nanoTime();
            ValidationReport r1 = ChainValidator.validate(chain, 1);
            singleNs += (System.nanoTime() - t0);
            if (!r1.isValid()) {
                throw new IllegalStateException("Benchmark chain failed 1-thread validation: " + r1.getProblems());
            }

            long t1 = System.nanoTime();
            ValidationReport rN = ChainValidator.validate(chain, multiThreads);
            multiNs += (System.nanoTime() - t1);
            if (!rN.isValid()) {
                throw new IllegalStateException("Benchmark chain failed multi-thread validation: " + rN.getProblems());
            }
        }

        return new BenchmarkRow(
                blockCount,
                (singleNs / 1_000_000.0) / measuredRuns,
                (multiNs / 1_000_000.0) / measuredRuns,
                multiThreads
        );
    }

    public static void main(String[] args) throws Exception {
        int[] sizes = {10, 50, 100, 250, 500};
        System.out.printf("%-10s | %-16s | %-16s | %-10s | %-14s%n",
                "Blocks", "1-Thread (ms)", "N-Thread (ms)", "Speedup", "Blocks/sec");
        System.out.println("-".repeat(78));
        for (int size : sizes) {
            BenchmarkRow row = runForSize(size, 2, 2, 5);
            double speedup = row.multiThreadMs > 0 ? row.singleThreadMs / row.multiThreadMs : 1.0;
            System.out.printf("%-10d | %-16.2f | %-16.2f | %-10.2fx | %-14.1f%n",
                    row.blockCount, row.singleThreadMs, row.multiThreadMs, speedup, row.blocksPerSecMulti);
        }
    }
}
