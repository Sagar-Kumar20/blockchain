package blockchain.supplychain.ui;

import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import java.util.List;

/**
 * Admin view of every product. It INHERITS the whole screen from
 * ProductListFrame and only OVERRIDES fetch() - reuse through inheritance.
 */
public class AllProductsFrame extends ProductListFrame {

    public AllProductsFrame() {
        super("All Products", "Every product registered on the network", null);
    }

    @Override
    protected List<Product> fetch() throws SupplyChainException {
        return new ProductDAO().findAll();
    }
}
