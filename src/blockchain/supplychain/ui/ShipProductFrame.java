package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.dao.ParticipantDAO;
import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.exception.InvalidInputException;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.service.BlockchainService;
import blockchain.supplychain.util.BackgroundTask;
import java.awt.Color;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JComboBox;

/** Ship a product to the next participant (role decided by getAllowedReceiverRole()). */
public class ShipProductFrame extends CustodyActionFrame {

    private JComboBox<Participant> receiverBox;

    public ShipProductFrame(Participant me, Runnable onSuccess) {
        super("Ship Product", "Send a product to a " + me.getAllowedReceiverRole(), me, onSuccess);
    }

    @Override
    protected String getActionText() {
        return "Ship Product";
    }

    @Override
    protected Color getActionColor() {
        return UITheme.WARNING;
    }

    /** Products I hold that are not already in transit or sold (Stream filter). */
    @Override
    protected List<Product> loadProducts() throws SupplyChainException {
        return new ProductDAO().findByOwner(me.getUserId()).stream()
                .filter(p -> p.getStatus() != ProductStatus.IN_TRANSIT && p.getStatus() != ProductStatus.SOLD)
                .collect(Collectors.toList());
    }

    @Override
    protected int addSpecificFields(int lx, int fx, int fw, int y) {
        addLabel("Ship To (" + me.getAllowedReceiverRole() + ")", lx, y, 175, 30);
        receiverBox = place(new JComboBox<>(), fx, y, fw, 30);
        BackgroundTask.run(this, () -> new ParticipantDAO().findActiveByRole(me.getAllowedReceiverRole()), list -> {
            for (Participant p : list) {
                receiverBox.addItem(p);
            }
        });
        return y + 46;
    }

    @Override
    protected void validateSpecific() throws SupplyChainException {
        if (receiverBox.getSelectedItem() == null) {
            throw new InvalidInputException("There is no active " + me.getAllowedReceiverRole()
                    + " to ship to. Ask the admin to approve one.");
        }
    }

    @Override
    protected Block perform(Product product, String location, String remarks) throws SupplyChainException {
        Participant receiver = (Participant) receiverBox.getSelectedItem();
        return new BlockchainService().shipProduct(me, product.getProductId(), receiver.getUserId(), location, remarks);
    }
}
