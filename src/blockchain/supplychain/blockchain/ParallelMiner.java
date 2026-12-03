package blockchain.supplychain.blockchain;

import blockchain.supplychain.exception.MiningException;
import blockchain.supplychain.model.SupplyChainTransaction;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

public final class ParallelMiner {

    public static final int DIFFICULTY = 4;
    public static final LongAdder LIVE_ATTEMPTS = new LongAdder();
    private static final int THREADS = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));

    private ParallelMiner() {
    }

    public static Block mine(int index, long timestampMs, String previousHash, SupplyChainTransaction tx)
            throws MiningException {
        return mine(index, timestampMs, previousHash, tx, DIFFICULTY);
    }

    public static Block mine(int index, long timestampMs, String previousHash, SupplyChainTransaction tx, int difficulty)
            throws MiningException {
        if (difficulty < 0) {
            throw new MiningException("Difficulty must be >= 0.", null);
        }
        Block candidate = new Block(index, timestampMs, previousHash, difficulty, tx, 0, null);
        String before = candidate.headerBeforeNonce();
        String after = candidate.headerAfterNonce();
        String target = Block.targetPrefix(difficulty);

        AtomicBoolean found = new AtomicBoolean(false);
        AtomicReference<long[]> winner = new AtomicReference<>();
        AtomicReference<String> winnerHash = new AtomicReference<>();
        LongAdder attempts = new LongAdder();
        LIVE_ATTEMPTS.reset();

        List<Callable<Void>> workers = new ArrayList<>();
        for (int w = 0; w < THREADS; w++) {
            final long start = w;
            workers.add(() -> {
                for (long nonce = start; !found.get(); nonce += THREADS) {
                    String hash = Block.hashFor(before, nonce, after);
                    attempts.increment();
                    LIVE_ATTEMPTS.increment();
                    if (hash.startsWith(target) && winner.compareAndSet(null, new long[] {nonce})) {
                        winnerHash.set(hash);
                        found.set(true);
                    }
                }
                return null;
            });
        }

        long t0 = System.currentTimeMillis();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS, r -> {
            Thread t = new Thread(r, "miner");
            t.setDaemon(true);
            return t;
        });
        try {
            pool.invokeAll(workers);
        } catch (InterruptedException e) {
            found.set(true);
            Thread.currentThread().interrupt();
            throw new MiningException("Mining was interrupted.", e);
        } finally {
            pool.shutdownNow();
        }

        long nonce = winner.get()[0];
        MiningResult result = new MiningResult(nonce, winnerHash.get(), attempts.sum(),
                System.currentTimeMillis() - t0, THREADS);
        Block mined = new Block(index, timestampMs, previousHash, difficulty, tx, nonce, winnerHash.get());
        mined.setMiningResult(result);
        return mined;
    }
}
