package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.service.BlockchainService;
import blockchain.supplychain.util.Validator;
import java.awt.Color;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JTextField;

/** Retailer sells a product to the final consumer - the last block of its journey. */
public class SellProductFrame extends CustodyActionFrame {

    private JTextField customer;

    public SellProductFrame(Participant me, Runnable onSuccess) {
        super("Sell to Consumer", "Record the final sale on the blockchain", me, onSuccess);
    }

    @Override
    protected String getActionText() {
        return "Record Sale";
    }

    @Override
    protected Color getActionColor() {
        return UITheme.SUCCESS;
    }

    @Override
    protected List<Product> loadProducts() throws SupplyChainException {
        return new ProductDAO().findByOwner(me.getUserId()).stream()
                .filter(p -> p.getStatus() == ProductStatus.AT_RETAILER)
                .collect(Collectors.toList());
    }

    @Override
    protected int addSpecificFields(int lx, int fx, int fw, int y) {
        addLabel("Customer Name", lx, y, 170, 30);
        customer = addTextField(fx, y, fw, 30);
        return y + 46;
    }

    @Override
    protected void validateSpecific() throws SupplyChainException {
        Validator.personName("Customer Name", customer.getText());
    }

    @Override
    protected Block perform(Product product, String location, String remarks) throws SupplyChainException {
        return new BlockchainService().sellProduct(me, product.getProductId(), customer.getText().trim(),
                location, remarks);
    }
}
