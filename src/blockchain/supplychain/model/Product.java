package blockchain.supplychain.model;

import java.time.LocalDateTime;

/**
 * A product tracked on the blockchain. The products table keeps its CURRENT
 * state (who holds it now); the blocks table keeps its full, tamper-proof HISTORY.
 */
public class Product {

    private final String productId;
    private final String name;
    private final ProductCategory category;
    private final String batchNo;
    private final int manufacturerId;
    private final String manufacturerName;
    private final int currentOwnerId;
    private final String currentOwnerName;
    private final Role currentOwnerRole;
    private final Integer pendingReceiverId;      // null when not in transit
    private final String pendingReceiverName;
    private final ProductStatus status;
    private final LocalDateTime createdAt;

    public Product(String productId, String name, ProductCategory category, String batchNo,
                   int manufacturerId, String manufacturerName, int currentOwnerId, String currentOwnerName,
                   Role currentOwnerRole, Integer pendingReceiverId, String pendingReceiverName,
                   ProductStatus status, LocalDateTime createdAt) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.batchNo = batchNo;
        this.manufacturerId = manufacturerId;
        this.manufacturerName = manufacturerName;
        this.currentOwnerId = currentOwnerId;
        this.currentOwnerName = currentOwnerName;
        this.currentOwnerRole = currentOwnerRole;
        this.pendingReceiverId = pendingReceiverId;
        this.pendingReceiverName = pendingReceiverName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getProductId()          { return productId; }
    public String getName()               { return name; }
    public ProductCategory getCategory()  { return category; }
    public String getBatchNo()            { return batchNo; }
    public int getManufacturerId()        { return manufacturerId; }
    public String getManufacturerName()   { return manufacturerName; }
    public int getCurrentOwnerId()        { return currentOwnerId; }
    public String getCurrentOwnerName()   { return currentOwnerName; }
    public Role getCurrentOwnerRole()     { return currentOwnerRole; }
    public Integer getPendingReceiverId() { return pendingReceiverId; }
    public String getPendingReceiverName() { return pendingReceiverName; }
    public ProductStatus getStatus()      { return status; }
    public LocalDateTime getCreatedAt()   { return createdAt; }

    /** Shown inside dropdowns (JComboBox<Product>). */
    @Override
    public String toString() {
        return productId + "  -  " + name;
    }
}
