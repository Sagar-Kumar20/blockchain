package blockchain.supplychain.model;

public enum ProductCategory {
    ELECTRONICS("Electronics"),
    PHARMACEUTICALS("Pharmaceuticals"),
    FOOD("Food & Beverages"),
    APPAREL("Apparel"),
    AUTOMOTIVE("Automotive Parts"),
    AGRICULTURE("Agriculture"),
    OTHER("Other");

    private final String label;

    ProductCategory(String label) {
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
