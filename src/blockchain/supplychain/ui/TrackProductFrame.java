package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.service.BlockchainService;
import blockchain.supplychain.service.ProductVerification;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.DateUtil;
import blockchain.supplychain.util.HashUtil;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.TableModelBuilder;
import blockchain.supplychain.util.Validator;
import java.awt.Color;
import java.awt.Font;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

/**
 * Anyone (even a customer without an account) can enter a product ID and see
 * its complete journey from the blockchain, plus whether the record is genuine.
 */
public class TrackProductFrame extends BaseFrame {

    private static final String[] COLUMNS = {"Block #", "Date & Time", "Event", "From", "To", "Location", "Remarks", "Block Hash"};

    private final JTextField idField;
    private final JButton verify;
    private final JPanel banner;
    private final JLabel bannerTitle, bannerText;
    private final JLabel nameValue, categoryValue, batchValue, makerValue, holderValue, statusValue;
    private final JourneyPanel journey = new JourneyPanel();
    private final JTable table = new JTable();
    private final LedgerCellRenderer renderer;

    public TrackProductFrame(String productId) {
        super("Track & Verify Product", "Complete product history straight from the blockchain", 1080, 700);

        addLabel("Product ID", 20, 14, 90, 30);
        idField = addTextField(110, 14, 230, 30);
        idField.setToolTipText("e.g. PRD-26-04817");
        verify = addButton(UITheme.button("Verify on Blockchain", UITheme.PURPLE), 350, 14, 200, 30);
        JButton close = addButton(UITheme.greyButton("Close"), 935, 14, 110, 30);

        banner = new JPanel(null);
        banner.setBounds(20, 56, 1025, 56);
        banner.setBackground(UITheme.BORDER);
        content.add(banner);
        bannerTitle = addValue(banner, "Enter a product ID and click Verify", 16, 6, 990, 24);
        bannerTitle.setFont(UITheme.font(Font.BOLD, 16));
        bannerText = addLabel(banner, "Every step of the product's journey is checked against the blockchain.", 16, 29, 990, 20);

        JPanel card = UITheme.card();
        card.setBounds(20, 122, 1025, 150);
        content.add(card);
        nameValue = detail(card, "Product", 16, 10);
        categoryValue = detail(card, "Category", 16, 38);
        batchValue = detail(card, "Batch", 16, 66);
        makerValue = detail(card, "Manufacturer", 16, 94);
        holderValue = detail(card, "Current Holder", 16, 122);
        statusValue = detail(card, "Status", 360, 10);
        journey.setBounds(360, 48, 650, 80);
        card.add(journey);

        UITheme.styleTable(table);
        renderer = (LedgerCellRenderer) table.getDefaultRenderer(Object.class);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBounds(20, 282, 1025, 300);
        content.add(scroll);

        verify.addActionListener(e -> runVerify());
        idField.addActionListener(e -> runVerify());
        close.addActionListener(e -> dispose());
        if (productId != null) {
            idField.setText(productId);
            runVerify();
        }
    }

    private JLabel detail(JPanel card, String label, int x, int y) {
        addLabel(card, label, x, y, 115, 22).setForeground(UITheme.MUTED);
        return addValue(card, "-", x + 115, y, 210, 22);
    }

    private void runVerify() {
        String id;
        try {
            id = Validator.productId(idField.getText());
        } catch (SupplyChainException ex) {
            MessageUtil.error(this, ex.getMessage());
            return;
        }
        idField.setText(id);
        verify.setEnabled(false);
        bannerTitle.setText("Verifying " + id + " ...");
        BackgroundTask.run(this, () -> new BlockchainService().verifyProduct(id), this::show,
                () -> verify.setEnabled(true));
    }

    private void show(ProductVerification v) {
        Product p = v.getProduct();
        ValidationReport r = v.getChainReport();
        nameValue.setText(p.getName());
        categoryValue.setText(p.getCategory().getLabel());
        batchValue.setText(p.getBatchNo());
        makerValue.setText(p.getManufacturerName());
        holderValue.setText(p.getStatus() == blockchain.supplychain.model.ProductStatus.SOLD
                ? "Sold to consumer" : p.getCurrentOwnerName());
        statusValue.setText(p.getStatus().getLabel()
                + (p.getPendingReceiverName() != null ? "  ->  " + p.getPendingReceiverName() : ""));
        statusValue.setForeground(LedgerCellRenderer.colorFor(p.getStatus()));
        journey.showProduct(p);

        if (v.isAuthentic()) {
            setBanner(UITheme.SUCCESS, "AUTHENTIC  -  record verified on the blockchain",
                    v.getHistory().size() + " events for this product; all " + r.getBlocksChecked()
                    + " blocks of the ledger passed hash, proof-of-work and link checks (" + r.getThreads()
                    + " threads, " + r.getMillis() + " ms).");
        } else if (!v.isProductHistoryIntact()) {
            setBanner(UITheme.DANGER, "WARNING  -  this product's history has been TAMPERED with",
                    "Invalid block(s): " + r.getInvalidBlocks() + ". Do not trust this record.");
        } else {
            setBanner(UITheme.WARNING, "CAUTION  -  the ledger failed its integrity check",
                    "This product's own blocks look fine, but block(s) " + r.getInvalidBlocks()
                    + " of the chain were modified.");
        }

        Set<Integer> bad = new HashSet<>(r.getInvalidBlocks());
        renderer.setFlaggedBlocks(bad.isEmpty() ? Collections.emptySet() : bad);
        List<Block> history = v.getHistory();
        table.setModel(TableModelBuilder.build(COLUMNS, history, (Block b) -> {
            SupplyChainTransaction t = b.getTransaction();
            return new Object[] {b.getIndex(), DateUtil.formatShort(b.getTimestampMs()), t.getType(), t.getFromParty(),
                t.getToParty(), t.getLocation(), t.getRemarks(), HashUtil.shortHash(b.getHash())};
        }));
        UITheme.setColumnWidths(table, 60, 135, 115, 150, 175, 130, 200, 120);
    }

    private void setBanner(Color color, String title, String text) {
        banner.setBackground(color);
        bannerTitle.setForeground(Color.WHITE);
        bannerText.setForeground(Color.WHITE);
        bannerTitle.setText(title);
        bannerText.setText(text);
    }
}
