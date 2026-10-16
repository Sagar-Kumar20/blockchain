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

/**
 * PROOF-OF-WORK MINING using several threads.
 *
 * Goal: find a nonce so that SHA-256(block data + nonce) starts with
 * DIFFICULTY zeros. There is no shortcut - you must try numbers one by one.
 *
 * MULTITHREADING: a thread pool (ExecutorService) runs N workers at the same
 * time. Worker 0 tries 0, N, 2N ...; worker 1 tries 1, N+1, 2N+1 ... so they
 * never repeat each other's work.
 *
 * Thread-safe tools used:
 *   AtomicBoolean   - "found" flag: the first worker to succeed sets it,
 *                     and every other worker sees it and stops
 *   AtomicReference - holds the winning result (compareAndSet = only one winner)
 *   LongAdder       - counts attempts from all threads without slow locking
 */
public final class ParallelMiner {

    /** Number of leading zeros the hash must have. 4 = about 65,000 tries on average. */
    public static final int DIFFICULTY = 4;

    /** Live attempt counter that the UI reads to show mining progress. */
    public static final LongAdder LIVE_ATTEMPTS = new LongAdder();

    private static final int THREADS = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));

    private ParallelMiner() {
    }

    /** Builds and mines a new block. Blocks until a valid nonce is found. */
    public static Block mine(int index, long timestampMs, String previousHash, SupplyChainTransaction tx)
            throws MiningException {
        Block candidate = new Block(index, timestampMs, previousHash, DIFFICULTY, tx, 0, null);
        String before = candidate.headerBeforeNonce();
        String after = candidate.headerAfterNonce();
        String target = Block.targetPrefix(DIFFICULTY);

        AtomicBoolean found = new AtomicBoolean(false);
        AtomicReference<long[]> winner = new AtomicReference<>();     // {nonce}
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
                        found.set(true);           // tell every other worker to stop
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
            pool.invokeAll(workers);               // waits until all workers have stopped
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
        Block mined = new Block(index, timestampMs, previousHash, DIFFICULTY, tx, nonce, winnerHash.get());
        mined.setMiningResult(result);
        return mined;
    }
}
