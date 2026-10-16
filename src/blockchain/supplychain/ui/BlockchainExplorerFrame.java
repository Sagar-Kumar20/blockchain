package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ChainValidator;
import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.dao.BlockDAO;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.DateUtil;
import blockchain.supplychain.util.HashUtil;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.TableModelBuilder;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Shows every block of the chain and validates it; tampered blocks turn red. */
public class BlockchainExplorerFrame extends BaseFrame {

    private static final String[] COLUMNS = {"Block #", "Timestamp", "Product", "Event", "From", "To",
        "Location", "Nonce", "Previous Hash", "Hash"};

    private final JTable table = new JTable();
    private final LedgerCellRenderer renderer;
    private final JTextField search;
    private final JLabel status;
    private final JButton validate;
    private List<Block> chain = new ArrayList<>();
    private List<Block> shown = new ArrayList<>();
    private ValidationReport lastReport;

    public BlockchainExplorerFrame() {
        super("Blockchain Explorer", "Every block of the supply-chain ledger", 1180, 680);
        addLabel("Product ID", 20, 14, 85, 30);
        search = addTextField(105, 14, 200, 30);
        JButton filter = addButton(UITheme.primaryButton("Filter"), 315, 14, 90, 30);
        JButton reload = addButton(UITheme.accentButton("Reload"), 415, 14, 100, 30);
        validate = addButton(UITheme.button("Validate Entire Chain", UITheme.PURPLE), 525, 14, 210, 30);
        JButton details = addButton(UITheme.primaryButton("View Block Details"), 745, 14, 180, 30);
        JButton close = addButton(UITheme.greyButton("Close"), 1035, 14, 110, 30);

        UITheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        renderer = (LedgerCellRenderer) table.getDefaultRenderer(Object.class);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBounds(20, 56, 1125, 450);
        content.add(scroll);

        status = addLabel("Loading blockchain...", 20, 514, 1125, 60);
        status.setVerticalAlignment(JLabel.TOP);
        status.setFont(UITheme.font(Font.BOLD, 13));

        filter.addActionListener(e -> showFiltered());
        search.addActionListener(e -> showFiltered());
        reload.addActionListener(e -> load());
        validate.addActionListener(e -> load());
        details.addActionListener(e -> showDetails());
        close.addActionListener(e -> dispose());
        load();
    }

    /** Loads the chain AND validates it, both on a background thread. */
    private void load() {
        validate.setEnabled(false);
        status.setForeground(UITheme.MUTED);
        status.setText("Loading and validating the blockchain...");
        BackgroundTask.run(this, () -> {
            List<Block> blocks = new BlockDAO().findAll();
            return new Object[] {blocks, ChainValidator.validate(blocks)};
        }, result -> {
            @SuppressWarnings("unchecked")
            List<Block> blocks = (List<Block>) result[0];
            chain = blocks;
            lastReport = (ValidationReport) result[1];
            showReport(lastReport);
            showFiltered();
            scrollToFirstProblem();
        }, () -> validate.setEnabled(true));
    }

    private void showReport(ValidationReport r) {
        renderer.setFlaggedBlocks(r.getInvalidBlocks());
        if (r.isValid()) {
            status.setForeground(UITheme.SUCCESS);
            status.setText("<html>CHAIN VALID - all " + r.getBlocksChecked() + " blocks passed the hash, proof-of-work and link checks "
                    + "(validated by " + r.getThreads() + " threads in " + r.getMillis() + " ms).</html>");
        } else {
            StringBuilder sb = new StringBuilder("<html>TAMPERING DETECTED in " + r.getInvalidBlocks().size()
                    + " block(s) - shown in red.<br>");
            int shownProblems = 0;
            for (Map.Entry<Integer, String> e : r.getProblems().entrySet()) {
                if (shownProblems++ == 2) {
                    sb.append("...");
                    break;
                }
                sb.append("Block #").append(e.getKey()).append(": ").append(e.getValue()).append("<br>");
            }
            status.setForeground(UITheme.DANGER);
            status.setText(sb.append("</html>").toString());
        }
    }

    private void showFiltered() {
        String text = search.getText().trim().toUpperCase();
        shown = chain.stream()
                .filter(b -> text.isEmpty() || (b.getTransaction().getProductId() != null
                        && b.getTransaction().getProductId().contains(text)))
                .collect(Collectors.toList());
        table.setModel(TableModelBuilder.build(COLUMNS, shown, (Block b) -> {
            SupplyChainTransaction t = b.getTransaction();
            return new Object[] {b.getIndex(), DateUtil.formatShort(b.getTimestampMs()),
                t.getProductId() == null ? "-" : t.getProductId(), t.getType(), t.getFromParty(), t.getToParty(),
                t.getLocation(), b.getNonce(), HashUtil.shortHash(b.getPreviousHash()), HashUtil.shortHash(b.getHash())};
        }));
        UITheme.setColumnWidths(table, 55, 130, 105, 115, 145, 165, 120, 70, 115, 115);
    }

    /** Selects and scrolls to the first tampered block so it is visible immediately. */
    private void scrollToFirstProblem() {
        if (lastReport == null || lastReport.isValid()) {
            return;
        }
        for (int view = 0; view < table.getRowCount(); view++) {
            Block b = shown.get(table.convertRowIndexToModel(view));
            if (lastReport.getInvalidBlocks().contains(b.getIndex())) {
                table.setRowSelectionInterval(view, view);
                table.scrollRectToVisible(table.getCellRect(Math.min(view + 3, table.getRowCount() - 1), 0, true));
                return;
            }
        }
    }

    private void showDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            MessageUtil.error(this, "Please select a block first.");
            return;
        }
        Block b = shown.get(table.convertRowIndexToModel(row));
        Block previous = b.getIndex() > 0 && b.getIndex() - 1 < chain.size() ? chain.get(b.getIndex() - 1) : null;
        JTextArea area = new JTextArea(BlockText.details(b, previous));
        area.setEditable(false);
        area.setFont(UITheme.mono(13));
        area.setBackground(new Color(248, 248, 252));
        JScrollPane pane = new JScrollPane(area);
        pane.setPreferredSize(new java.awt.Dimension(820, 430));
        JOptionPane.showMessageDialog(this, pane, "Block #" + b.getIndex(), JOptionPane.PLAIN_MESSAGE);
    }
}
