package blockchain.supplychain.service;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.model.Product;
import java.util.Collections;
import java.util.List;

/** Everything shown on the "Verify Product" screen. */
public final class ProductVerification {

    private final Product product;
    private final List<Block> history;
    private final ValidationReport chainReport;

    public ProductVerification(Product product, List<Block> history, ValidationReport chainReport) {
        this.product = product;
        this.history = history;
        this.chainReport = chainReport;
    }

    public Product getProduct()              { return product; }
    public List<Block> getHistory()          { return Collections.unmodifiableList(history); }
    public ValidationReport getChainReport() { return chainReport; }

    /** True if none of THIS product's blocks is among the invalid blocks. */
    public boolean isProductHistoryIntact() {
        for (Block b : history) {
            if (chainReport.getInvalidBlocks().contains(b.getIndex())) {
                return false;
            }
        }
        return true;
    }

    /** Genuine only if the whole ledger is valid. */
    public boolean isAuthentic() {
        return chainReport.isValid();
    }
}
