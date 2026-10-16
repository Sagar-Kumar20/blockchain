package blockchain.supplychain.model;

import java.time.LocalDateTime;

/** One row of the tamper_log table (used by the Tamper Simulator demo). */
public class TamperRecord {

    private final int id;
    private final int blockIndex;
    private final String field;
    private final String originalValue;
    private final String newValue;
    private final boolean hashRecalculated;
    private final LocalDateTime time;
    private final boolean restored;

    public TamperRecord(int id, int blockIndex, String field, String originalValue, String newValue,
                        boolean hashRecalculated, LocalDateTime time, boolean restored) {
        this.id = id;
        this.blockIndex = blockIndex;
        this.field = field;
        this.originalValue = originalValue;
        this.newValue = newValue;
        this.hashRecalculated = hashRecalculated;
        this.time = time;
        this.restored = restored;
    }

    public int getId()                  { return id; }
    public int getBlockIndex()          { return blockIndex; }
    public String getField()            { return field; }
    public String getOriginalValue()    { return originalValue; }
    public String getNewValue()         { return newValue; }
    public boolean isHashRecalculated() { return hashRecalculated; }
    public LocalDateTime getTime()      { return time; }
    public boolean isRestored()         { return restored; }
}
