package blockchain.supplychain.ui;

import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.TableModelBuilder;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

/**
 * Products currently held by one participant.
 * AllProductsFrame (admin) EXTENDS this class and only overrides fetch().
 */
public class ProductListFrame extends BaseFrame {

    private static final String[] COLUMNS = {"Product ID", "Name", "Category", "Batch", "Manufacturer",
        "Current Holder", "Status", "In Transit To"};
    private static final String ALL = "All Statuses";

    private final Participant owner;
    private final JTable table = new JTable();
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JTextField search;
    private final JLabel count;
    private List<Product> loaded = new ArrayList<>();
    private List<Product> shown = new ArrayList<>();

    public ProductListFrame(Participant owner) {
        this("My Products", "Products currently in your custody", owner);
    }

    protected ProductListFrame(String title, String subtitle, Participant owner) {
        super(title, subtitle, 1060, 640);
        this.owner = owner;
        addLabel("Status", 20, 15, 55, 30);
        statusFilter.addItem(ALL);
        for (ProductStatus s : ProductStatus.values()) {
            statusFilter.addItem(s.getLabel());
        }
        place(statusFilter, 75, 15, 175, 30);
        addLabel("Search", 270, 15, 60, 30);
        search = addTextField(330, 15, 260, 30);
        search.setToolTipText("Product ID, name, batch or company");
        JButton find = addButton(UITheme.primaryButton("Search"), 600, 15, 95, 30);
        count = addLabel("", 715, 15, 320, 30);
        count.setForeground(UITheme.MUTED);

        UITheme.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBounds(20, 58, 1005, 412);
        content.add(scroll);

        JButton track = addButton(UITheme.button("Track Selected Product", UITheme.PURPLE), 20, 482, 220, 40);
        JButton reload = addButton(UITheme.accentButton("Reload"), 250, 482, 120, 40);
        JButton print = addButton(UITheme.greyButton("Print"), 380, 482, 120, 40);
        JButton close = addButton(UITheme.greyButton("Close"), 885, 482, 140, 40);

        statusFilter.addActionListener(e -> showFiltered());
        find.addActionListener(e -> showFiltered());
        search.addActionListener(e -> showFiltered());
        reload.addActionListener(e -> load());
        track.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                MessageUtil.error(this, "Please select a product first.");
            } else {
                new TrackProductFrame(shown.get(table.convertRowIndexToModel(row)).getProductId()).setVisible(true);
            }
        });
        print.addActionListener(e -> {
            try {
                table.print();
            } catch (java.awt.print.PrinterException ex) {
                MessageUtil.error(this, "Could not print: " + ex.getMessage());
            }
        });
        close.addActionListener(e -> dispose());
        load();
    }

    /** Which products to show. Overridden by AllProductsFrame. */
    protected List<Product> fetch() throws SupplyChainException {
        return new ProductDAO().findByOwner(owner.getUserId());
    }

    protected final void load() {
        count.setText("Loading...");
        BackgroundTask.run(this, this::fetch, list -> {
            loaded = list;
            showFiltered();
        });
    }

    /** Filters the loaded List with the Stream API (no new database query). */
    private void showFiltered() {
        String status = (String) statusFilter.getSelectedItem();
        String text = search.getText().trim().toLowerCase();
        shown = loaded.stream()
                .filter(p -> ALL.equals(status) || p.getStatus().getLabel().equals(status))
                .filter(p -> text.isEmpty()
                        || p.getProductId().toLowerCase().contains(text)
                        || p.getName().toLowerCase().contains(text)
                        || p.getBatchNo().toLowerCase().contains(text)
                        || p.getManufacturerName().toLowerCase().contains(text)
                        || p.getCurrentOwnerName().toLowerCase().contains(text))
                .collect(Collectors.toList());
        table.setModel(TableModelBuilder.build(COLUMNS, shown, (Product p) -> new Object[] {
            p.getProductId(), p.getName(), p.getCategory(), p.getBatchNo(), p.getManufacturerName(),
            p.getCurrentOwnerName(), p.getStatus(), p.getPendingReceiverName() == null ? "" : p.getPendingReceiverName()
        }));
        UITheme.setColumnWidths(table, 110, 170, 120, 90, 150, 150, 120, 140);
        count.setText(shown.size() + " of " + loaded.size() + " products shown");
        count.setFont(UITheme.font(Font.PLAIN, 13));
    }
}
