package blockchain.supplychain.model;

import java.util.Map;

/** Numbers shown on the admin dashboard. */
public class DashboardStats {

    private final int participants;
    private final int pendingApprovals;
    private final int products;
    private final int blocks;
    private final Map<ProductStatus, Integer> productsByStatus;   // EnumMap

    public DashboardStats(int participants, int pendingApprovals, int products, int blocks,
                          Map<ProductStatus, Integer> productsByStatus) {
        this.participants = participants;
        this.pendingApprovals = pendingApprovals;
        this.products = products;
        this.blocks = blocks;
        this.productsByStatus = productsByStatus;
    }

    public int getParticipants()     { return participants; }
    public int getPendingApprovals() { return pendingApprovals; }
    public int getProducts()         { return products; }
    public int getBlocks()           { return blocks; }
    public Map<ProductStatus, Integer> getProductsByStatus() { return productsByStatus; }
}
