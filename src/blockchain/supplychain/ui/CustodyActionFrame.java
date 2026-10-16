package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.Validator;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

/**
 * ABSTRACT screen shared by Ship, Receive and Sell (TEMPLATE METHOD pattern).
 *
 * This class builds the common form (product dropdown, location, remarks,
 * mining status, buttons) and handles the click. Each child only fills in
 * what is different:
 *   loadProducts()        which products may be chosen
 *   addSpecificFields()   extra inputs (e.g. receiver, customer name)
 *   perform()             which BlockchainService method to call
 */
public abstract class CustodyActionFrame extends BaseFrame implements ActionListener {

    protected final Participant me;
    private final Runnable onSuccess;
    private final JComboBox<Product> productBox = new JComboBox<>();
    private final JLabel productInfo;
    private final JTextField location, remarks;
    private final MiningStatusLabel mining = new MiningStatusLabel();
    private final JButton submit, cancel;

    protected CustodyActionFrame(String title, String subtitle, Participant me, Runnable onSuccess) {
        super(title, subtitle, 660, 520);
        this.me = me;
        this.onSuccess = onSuccess;
        int lx = 40, fx = 220, fw = 380, y = 25;
        addLabel("Product", lx, y, 170, 30);
        place(productBox, fx, y, fw, 30);
        y += 34;
        productInfo = addLabel("Loading products...", fx, y, fw, 20);
        productInfo.setFont(UITheme.font(Font.ITALIC, 12));
        productInfo.setForeground(UITheme.MUTED);
        y += 32;
        y = addSpecificFields(lx, fx, fw, y);
        addLabel("Current Location", lx, y, 170, 30); location = addTextField(fx, y, fw, 30); y += 46;
        location.setText(me.getLocation());
        addLabel("Remarks (optional)", lx, y, 170, 30); remarks = addTextField(fx, y, fw, 30); y += 46;
        place(mining, lx, y, 580, 24);
        y += 36;
        submit = addButton(UITheme.button(getActionText(), getActionColor()), fx, y, 230, 40);
        cancel = addButton(UITheme.greyButton("Cancel"), fx + 240, y, 140, 40);
        submit.addActionListener(this);
        cancel.addActionListener(this);
        submit.setEnabled(false);
        productBox.addActionListener(e -> showInfo());
        load();
    }

    // ---------------- parts each child class provides ----------------

    protected abstract String getActionText();

    protected abstract Color getActionColor();

    /** Products this participant may use for this action (runs on a background thread). */
    protected abstract List<Product> loadProducts() throws SupplyChainException;

    /** Adds child-specific inputs starting at y; returns the next free y. */
    protected int addSpecificFields(int lx, int fx, int fw, int y) {
        return y;
    }

    /** Reads and validates the child-specific inputs (called before perform). */
    protected void validateSpecific() throws SupplyChainException {
    }

    protected abstract Block perform(Product product, String location, String remarks) throws SupplyChainException;

    // ---------------- shared behaviour ----------------

    private void load() {
        BackgroundTask.run(this, this::loadProducts, list -> {
            productBox.removeAllItems();
            for (Product p : list) {
                productBox.addItem(p);
            }
            if (list.isEmpty()) {
                productInfo.setText("No products are available for this action right now.");
                productInfo.setForeground(UITheme.DANGER);
            } else {
                submit.setEnabled(true);
                showInfo();
            }
        });
    }

    private void showInfo() {
        Product p = (Product) productBox.getSelectedItem();
        if (p != null) {
            productInfo.setForeground(UITheme.MUTED);
            productInfo.setText(p.getCategory() + "  |  Batch " + p.getBatchNo() + "  |  " + p.getStatus()
                    + (p.getPendingReceiverName() != null ? "  |  from " + p.getCurrentOwnerName() : ""));
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == cancel) {
            dispose();
            return;
        }
        Product p = (Product) productBox.getSelectedItem();
        try {
            if (p == null) {
                throw new SupplyChainException("Please choose a product.");
            }
            validateSpecific();
            String loc = Validator.requireText("Location", location.getText(), 100);
            String rem = Validator.optionalText("Remarks", remarks.getText(), 150);
            if (!MessageUtil.confirm(this, getActionText() + "\n" + p + "?\n\nThis will be recorded permanently on the blockchain.")) {
                return;
            }
            submit.setEnabled(false);
            mining.start();
            BackgroundTask.run(this, () -> perform(p, loc, rem), block -> {
                mining.stop("Block #" + block.getIndex() + " mined");
                MessageUtil.info(this, getActionText() + " completed for " + p.getProductId() + ".\n\n" + BlockText.mined(block));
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
