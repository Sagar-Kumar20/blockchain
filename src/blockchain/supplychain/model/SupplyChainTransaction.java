package blockchain.supplychain.model;

/**
 * The data stored INSIDE a block: one supply-chain event.
 * IMMUTABLE (all fields final, no setters) - once recorded, it never changes.
 */
public final class SupplyChainTransaction {

    private final String productId;          // null for the genesis block
    private final TransactionType type;
    private final Integer fromId;            // null when not a registered participant
    private final String fromParty;
    private final Integer toId;
    private final String toParty;
    private final String location;
    private final String remarks;

    public SupplyChainTransaction(String productId, TransactionType type, Integer fromId, String fromParty,
                                  Integer toId, String toParty, String location, String remarks) {
        this.productId = productId;
        this.type = type;
        this.fromId = fromId;
        this.fromParty = fromParty;
        this.toId = toId;
        this.toParty = toParty;
        this.location = location;
        this.remarks = remarks;
    }

    public String getProductId()     { return productId; }
    public TransactionType getType() { return type; }
    public Integer getFromId()       { return fromId; }
    public String getFromParty()     { return fromParty; }
    public Integer getToId()         { return toId; }
    public String getToParty()       { return toParty; }
    public String getLocation()      { return location; }
    public String getRemarks()       { return remarks; }

    /**
     * One fixed text form of all the data. This exact text goes into the
     * block's SHA-256 hash, so changing ANY field changes the hash.
     */
    public String toHashData() {
        return s(productId) + "|" + type.name() + "|" + s(fromId) + "|" + s(fromParty) + "|"
                + s(toId) + "|" + s(toParty) + "|" + s(location) + "|" + s(remarks);
    }

    private static String s(Object o) {
        return o == null ? "" : o.toString();
    }
}
