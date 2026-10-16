package blockchain.supplychain.model;

/** The kind of event recorded inside a block. */
public enum TransactionType {
    GENESIS("Genesis Block"),
    CREATED("Product Created"),
    SHIPPED("Shipped"),
    RECEIVED("Received"),
    SOLD("Sold");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
