package blockchain.supplychain.blockchain;

import blockchain.supplychain.model.TransactionType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class ChainValidator {

    private static final int DEFAULT_THREADS = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));

    private ChainValidator() {
    }

    public static ValidationReport validate(List<Block> chain) {
        return validate(chain, DEFAULT_THREADS);
    }

    public static ValidationReport validate(List<Block> chain, int requestedThreads) {
        long t0 = System.currentTimeMillis();
        int n = chain.size();
        if (n == 0) {
            return new ValidationReport(0, Map.of(), System.currentTimeMillis() - t0, 1);
        }
        int threads = Math.max(1, Math.min(requestedThreads, n));
        int chunk = (n + threads - 1) / threads;

        List<Callable<Map<Integer, String>>> tasks = new ArrayList<>();
        for (int start = 0; start < n; start += chunk) {
            final int from = start;
            final int to = Math.min(n, start + chunk);
            tasks.add(() -> checkRange(chain, from, to));
        }

        Map<Integer, String> problems = new HashMap<>();
        ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
            Thread t = new Thread(r, "chain-validator");
            t.setDaemon(true);
            return t;
        });
        try {
            for (Future<Map<Integer, String>> f : pool.invokeAll(tasks)) {
                problems.putAll(f.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            problems.put(-1, "Validation was interrupted.");
        } catch (ExecutionException e) {
            problems.put(-1, "Validation failed: " + e.getCause());
        } finally {
            pool.shutdown();
        }
        return new ValidationReport(n, problems, System.currentTimeMillis() - t0, threads);
    }

    private static Map<Integer, String> checkRange(List<Block> chain, int from, int to) {
        Map<Integer, String> problems = new HashMap<>();
        for (int i = from; i < to; i++) {
            Block b = chain.get(i);
            List<String> reasons = new ArrayList<>();
            if (b.getIndex() != i) {
                reasons.add("index should be " + i + " but is " + b.getIndex());
            }
            if (!b.isHashValid()) {
                reasons.add("DATA MODIFIED - stored hash does not match the recalculated hash");
            }
            if (!b.hasValidProofOfWork()) {
                reasons.add("INVALID PROOF-OF-WORK - hash does not start with "
                        + Block.targetPrefix(b.getDifficulty()));
            }
            if (i == 0) {
                if (!Block.GENESIS_PREVIOUS_HASH.equals(b.getPreviousHash())
                        || b.getTransaction().getType() != TransactionType.GENESIS) {
                    reasons.add("genesis block is not valid");
                }
            } else {
                if (!b.getPreviousHash().equals(chain.get(i - 1).getHash())) {
                    reasons.add("CHAIN BROKEN - previous hash does not match block #" + (i - 1));
                }
                if (!b.getTransaction().hasSignature()) {
                    reasons.add("MISSING SIGNATURE - supply-chain transaction is not digitally signed");
                } else if (!b.getTransaction().isSignatureValid()) {
                    reasons.add("INVALID SIGNATURE - ECDSA signature verification failed");
                }
            }
            if (!reasons.isEmpty()) {
                problems.put(b.getIndex(), String.join("; ", reasons));
            }
        }
        return problems;
    }
}
