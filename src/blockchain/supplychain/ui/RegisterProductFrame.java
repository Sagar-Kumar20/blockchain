package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.ProductCategory;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.service.BlockchainService;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.Validator;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/** Manufacturer registers a new product -> a "Product Created" block is mined. */
public class RegisterProductFrame extends BaseFrame implements ActionListener {

    private final Participant manufacturer;
    private final Runnable onSuccess;
    private final JTextField name, batch, location, remarks;
    private final JComboBox<ProductCategory> category = new JComboBox<>(ProductCategory.values());
    private final MiningStatusLabel mining = new MiningStatusLabel();
    private final JButton submit, cancel;

    public RegisterProductFrame(Participant manufacturer, Runnable onSuccess) {
        super("Register New Product", "The product's origin is written permanently to the blockchain", 640, 540);
        this.manufacturer = manufacturer;
        this.onSuccess = onSuccess;
        int lx = 40, fx = 220, fw = 360, y = 25;
        addLabel("Product Name", lx, y, 170, 30);        name = addTextField(fx, y, fw, 30); y += 46;
        addLabel("Category", lx, y, 170, 30);            place(category, fx, y, fw, 30); y += 46;
        addLabel("Batch / Lot Number", lx, y, 170, 30);  batch = addTextField(fx, y, fw, 30); y += 46;
        addLabel("Manufacturing Site", lx, y, 170, 30);  location = addTextField(fx, y, fw, 30); y += 46;
        location.setText(manufacturer.getLocation());
        addLabel("Remarks (optional)", lx, y, 170, 30);  remarks = addTextField(fx, y, fw, 30); y += 40;
        addHint("e.g. quality check passed, expiry date, certificate number", fx, y, fw);
        y += 30;
        place(mining, lx, y, 560, 24);
        y += 36;
        submit = addButton(UITheme.primaryButton("Register & Mine Block"), fx, y, 210, 40);
        cancel = addButton(UITheme.greyButton("Cancel"), fx + 220, y, 140, 40);
        submit.addActionListener(this);
        cancel.addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == cancel) {
            dispose();
            return;
        }
        try {
            String n = Validator.requireText("Product Name", name.getText(), 80);
            String b = Validator.requireText("Batch Number", batch.getText(), 30);
            String loc = Validator.requireText("Manufacturing Site", location.getText(), 100);
            String rem = Validator.optionalText("Remarks", remarks.getText(), 80);
            ProductCategory cat = (ProductCategory) category.getSelectedItem();
            submit.setEnabled(false);
            mining.start();
            // Mining runs on a background thread - the window keeps updating the counter
            BackgroundTask.run(this, () -> new BlockchainService().registerProduct(manufacturer, n, cat, b, loc, rem),
                    (Block block) -> {
                        mining.stop("Block #" + block.getIndex() + " mined");
                        MessageUtil.info(this, "Product registered!\n\nProduct ID     : "
                                + block.getTransaction().getProductId() + "\n\n" + BlockText.mined(block));
                        onSuccess.run();
                        dispose();
                    }, () -> {
                        submit.setEnabled(true);
                        if (isDisplayable()) {
                            mining.stopWithError();
                        }
                    });
        } catch (SupplyChainException ex) {
            MessageUtil.error(this, ex.getMessage());
        }
    }
}
