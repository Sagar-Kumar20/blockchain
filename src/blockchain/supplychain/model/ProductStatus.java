package blockchain.supplychain.model;

/** Where a product is right now in the supply chain. */
public enum ProductStatus {
    AT_MANUFACTURER("At Manufacturer"),
    IN_TRANSIT("In Transit"),
    AT_DISTRIBUTOR("At Distributor"),
    AT_RETAILER("At Retailer"),
    SOLD("Sold to Consumer");

    private final String label;

    ProductStatus(String label) {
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
