package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.service.BlockchainService;
import java.awt.Color;
import java.util.List;

/** Confirm that a shipped product has arrived - custody moves to me. */
public class ReceiveProductFrame extends CustodyActionFrame {

    public ReceiveProductFrame(Participant me, Runnable onSuccess) {
        super("Receive Shipment", "Confirm delivery of products shipped to you", me, onSuccess);
    }

    @Override
    protected String getActionText() {
        return "Confirm Receipt";
    }

    @Override
    protected Color getActionColor() {
        return UITheme.ACCENT;
    }

    @Override
    protected List<Product> loadProducts() throws SupplyChainException {
        return new ProductDAO().findIncoming(me.getUserId());
    }

    @Override
    protected Block perform(Product product, String location, String remarks) throws SupplyChainException {
        return new BlockchainService().receiveProduct(me, product.getProductId(), location, remarks);
    }
}
