package blockchain.supplychain.model;

/**
 * Block fields that the Tamper Simulator may change.
 * Column names can NOT be passed as PreparedStatement parameters (only values
 * can), so we only allow this fixed whitelist - user text never becomes SQL.
 */
public enum TamperField {
    LOCATION("location", "Location"),
    REMARKS("remarks", "Remarks"),
    TO_PARTY("to_party", "To Party");

    private final String column;
    private final String label;

    TamperField(String column, String label) {
        this.column = column;
        this.label = label;
    }

    public String getColumn() { return column; }
    public String getLabel()  { return label; }

    @Override
    public String toString() {
        return label;
    }
}
