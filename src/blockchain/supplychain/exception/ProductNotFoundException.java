package blockchain.supplychain.exception;

public class ProductNotFoundException extends SupplyChainException {

    public ProductNotFoundException(String productId) {
        super("No product with ID " + productId + " exists on the blockchain.");
    }
}
