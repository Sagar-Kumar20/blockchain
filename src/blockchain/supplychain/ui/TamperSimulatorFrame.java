package blockchain.supplychain.ui;

import blockchain.supplychain.dao.TamperDAO;
import blockchain.supplychain.exception.InvalidInputException;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.TamperField;
import blockchain.supplychain.model.TamperRecord;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.DateUtil;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.TableModelBuilder;
import blockchain.supplychain.util.Validator;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/**
 * DEMO SCREEN - shows WHY a blockchain is tamper-evident.
 * It edits a block directly in the database (like a hacker would), so you
 * can then open the Blockchain Explorer and watch the change being detected.
 * Every change is logged and can be restored.
 */
public class TamperSimulatorFrame extends BaseFrame {

    private static final String[] COLUMNS = {"Log ID", "Block #", "Field", "Original Value", "Changed To",
        "Hash Rewritten", "Time", "Restored"};

    private final Runnable afterChange;
    private final JTextField blockField, valueField;
    private final JComboBox<TamperField> fieldBox = new JComboBox<>(TamperField.values());
    private final JCheckBox smart;
    private final JTable table = new JTable();
    private List<TamperRecord> records = new ArrayList<>();

    public TamperSimulatorFrame(Runnable afterChange) {
        super("Tamper Simulator", "Attack the ledger on purpose and watch the blockchain catch it", 1000, 680);
        this.afterChange = afterChange;

        JTextArea info = new JTextArea(
                "How it works: this edits a block directly in MySQL, bypassing the blockchain - exactly what a dishonest\n"
                + "insider could try. The stored hash no longer matches the data, so validation flags the block.\n"
                + "Tick 'smarter attacker' to also rewrite that block's hash: then its proof-of-work fails AND the next\n"
                + "block's previous-hash link breaks. While the ledger is invalid, new transactions are refused.");
        info.setEditable(false);
        info.setFont(UITheme.font(Font.PLAIN, 13));
        info.setBackground(UITheme.CARD);
        info.setBorder(javax.swing.BorderFactory.createLineBorder(UITheme.BORDER));
        info.setBounds(20, 12, 945, 78);
        content.add(info);

        addLabel("Block #", 20, 104, 70, 30);
        blockField = addTextField(85, 104, 80, 30);
        addLabel("Field", 185, 104, 45, 30);
        place(fieldBox, 230, 104, 140, 30);
        addLabel("New Value", 390, 104, 85, 30);
        valueField = addTextField(475, 104, 260, 30);
        valueField.setText("Fake Warehouse");
        smart = new JCheckBox("Smarter attacker: also rewrite this block's hash");
        smart.setFont(UITheme.font(Font.PLAIN, 13));
        smart.setBackground(UITheme.BACKGROUND);
        smart.setBounds(20, 142, 420, 26);
        content.add(smart);
        JButton tamper = addButton(UITheme.dangerButton("Tamper Block"), 755, 104, 210, 30);
        JButton explorer = addButton(UITheme.button("Open Explorer to Check", UITheme.PURPLE), 755, 140, 210, 30);

        UITheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBounds(20, 182, 945, 330);
        content.add(scroll);

        JButton restore = addButton(UITheme.button("Restore Selected", UITheme.SUCCESS), 20, 524, 180, 40);
        JButton restoreAll = addButton(UITheme.accentButton("Restore Everything"), 210, 524, 190, 40);
        JButton close = addButton(UITheme.greyButton("Close"), 825, 524, 140, 40);

        tamper.addActionListener(e -> doTamper());
        explorer.addActionListener(e -> new BlockchainExplorerFrame().setVisible(true));
        restore.addActionListener(e -> doRestore(false));
        restoreAll.addActionListener(e -> doRestore(true));
        close.addActionListener(e -> dispose());
        load();
    }

    private void load() {
        BackgroundTask.run(this, () -> new TamperDAO().findAll(), list -> {
            records = list;
            table.setModel(TableModelBuilder.build(COLUMNS, list, (TamperRecord r) -> new Object[] {
                r.getId(), r.getBlockIndex(), TamperField.valueOf(r.getField()).getLabel(), r.getOriginalValue(),
                r.getNewValue(), r.isHashRecalculated() ? "Yes" : "No", DateUtil.format(r.getTime()),
                r.isRestored() ? "Yes" : "NO - still tampered"
            }));
            UITheme.setColumnWidths(table, 55, 60, 80, 170, 170, 115, 160, 135);
        });
    }

    private void doTamper() {
        try {
            int index;
            try {
                index = Integer.parseInt(blockField.getText().trim());
            } catch (NumberFormatException ex) {
                throw new InvalidInputException("Block # must be a whole number, e.g. 3.");
            }
            String value = Validator.requireText("New Value", valueField.getText(), 100);
            TamperField field = (TamperField) fieldBox.getSelectedItem();
            boolean rewriteHash = smart.isSelected();
            if (!MessageUtil.confirm(this, "This will secretly change block #" + index + " (" + field + ") in the database.\n"
                    + "It is only a demonstration and can be restored afterwards. Continue?")) {
                return;
            }
            BackgroundTask.run(this, () -> {
                new TamperDAO().tamper(index, field, value, rewriteHash);
                return Boolean.TRUE;
            }, ok -> {
                MessageUtil.info(this, "Block #" + index + " was modified directly in the database.\n"
                        + "Open the Blockchain Explorer (or Audit Ledger Now) to see it detected.");
                load();
                afterChange.run();
            });
        } catch (SupplyChainException ex) {
            MessageUtil.error(this, ex.getMessage());
        }
    }

    private void doRestore(boolean all) {
        TamperRecord selected = null;
        if (!all) {
            int row = table.getSelectedRow();
            if (row < 0) {
                MessageUtil.error(this, "Please select a log entry first.");
                return;
            }
            selected = records.get(table.convertRowIndexToModel(row));
            if (selected.isRestored()) {
                MessageUtil.error(this, "This change has already been restored.");
                return;
            }
        }
        final TamperRecord target = selected;
        BackgroundTask.run(this, () -> all ? new TamperDAO().restoreAll() : new TamperDAO().restore(target.getId()), n -> {
            MessageUtil.info(this, n == 0 ? "Nothing to restore." : n + " change(s) undone. The original data and hashes are back.");
            load();
            afterChange.run();
        });
    }
}
