package blockchain.supplychain.blockchain;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Result of checking the whole chain.
 * problems is a TreeMap<blockIndex, reason>: a SORTED map, so the first key
 * is always the earliest broken block.
 */
public final class ValidationReport {

    private final int blocksChecked;
    private final TreeMap<Integer, String> problems;
    private final long millis;
    private final int threads;

    public ValidationReport(int blocksChecked, Map<Integer, String> problems, long millis, int threads) {
        this.blocksChecked = blocksChecked;
        this.problems = new TreeMap<>(problems);
        this.millis = millis;
        this.threads = threads;
    }

    public boolean isValid()          { return problems.isEmpty(); }
    public int getBlocksChecked()     { return blocksChecked; }
    public long getMillis()           { return millis; }
    public int getThreads()           { return threads; }

    public Map<Integer, String> getProblems() {
        return Collections.unmodifiableMap(problems);
    }

    public Set<Integer> getInvalidBlocks() {
        return Collections.unmodifiableSet(problems.keySet());
    }

    /** -1 if the chain is valid. */
    public int getFirstInvalidBlock() {
        return problems.isEmpty() ? -1 : problems.firstKey();
    }
}
