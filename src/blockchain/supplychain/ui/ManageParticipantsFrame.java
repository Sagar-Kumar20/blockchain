package blockchain.supplychain.ui;

import blockchain.supplychain.dao.ParticipantDAO;
import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.TableModelBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Admin: approve new participants, block or unblock existing ones. */
public class ManageParticipantsFrame extends BaseFrame {

    private static final String[] COLUMNS = {"ID", "Company", "Contact Person", "Role", "Location", "Email", "Phone", "Status"};
    private static final String ALL = "All";

    private final Runnable onChange;
    private final JTable table = new JTable();
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JTextField search;
    private final JLabel count;
    private List<Participant> loaded = new ArrayList<>();
    private List<Participant> shown = new ArrayList<>();

    public ManageParticipantsFrame(Runnable onChange) {
        super("Manage Participants", "Approve, block or unblock supply-chain members", 1060, 640);
        this.onChange = onChange;
        addLabel("Status", 20, 15, 55, 30);
        statusFilter.addItem(ALL);
        for (ParticipantStatus s : ParticipantStatus.values()) {
            statusFilter.addItem(s.name());
        }
        place(statusFilter, 75, 15, 140, 30);
        addLabel("Search", 235, 15, 60, 30);
        search = addTextField(295, 15, 260, 30);
        JButton find = addButton(UITheme.primaryButton("Search"), 565, 15, 95, 30);
        JButton reload = addButton(UITheme.accentButton("Reload"), 670, 15, 95, 30);
        count = addLabel("", 785, 15, 250, 30);
        count.setForeground(UITheme.MUTED);

        UITheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBounds(20, 58, 1005, 412);
        content.add(scroll);

        JButton approve = addButton(UITheme.button("Approve", UITheme.SUCCESS), 20, 482, 140, 40);
        JButton block = addButton(UITheme.dangerButton("Block"), 170, 482, 140, 40);
        JButton unblock = addButton(UITheme.button("Unblock", UITheme.WARNING), 320, 482, 140, 40);
        JButton close = addButton(UITheme.greyButton("Close"), 885, 482, 140, 40);

        statusFilter.addActionListener(e -> showFiltered());
        find.addActionListener(e -> showFiltered());
        search.addActionListener(e -> showFiltered());
        reload.addActionListener(e -> load());
        approve.addActionListener(e -> change(ParticipantStatus.ACTIVE, "approve", ParticipantStatus.PENDING));
        block.addActionListener(e -> change(ParticipantStatus.BLOCKED, "block", ParticipantStatus.ACTIVE));
        unblock.addActionListener(e -> change(ParticipantStatus.ACTIVE, "unblock", ParticipantStatus.BLOCKED));
        close.addActionListener(e -> dispose());
        load();
    }

    private void load() {
        BackgroundTask.run(this, () -> new ParticipantDAO().findAll(), list -> {
            loaded = list;
            showFiltered();
        });
    }

    private void showFiltered() {
        String status = (String) statusFilter.getSelectedItem();
        String text = search.getText().trim().toLowerCase();
        shown = loaded.stream()
                .filter(p -> ALL.equals(status) || p.getStatus().name().equals(status))
                .filter(p -> text.isEmpty() || p.getCompany().toLowerCase().contains(text)
                        || p.getFullName().toLowerCase().contains(text) || p.getLocation().toLowerCase().contains(text))
                .collect(Collectors.toList());
        table.setModel(TableModelBuilder.build(COLUMNS, shown, (Participant p) -> new Object[] {
            p.getUserId(), p.getCompany(), p.getFullName(), p.getRole(), p.getLocation(), p.getEmail(), p.getPhone(), p.getStatus()
        }));
        UITheme.setColumnWidths(table, 45, 180, 150, 110, 130, 180, 100, 90);
        long pending = loaded.stream().filter(p -> p.getStatus() == ParticipantStatus.PENDING).count();
        count.setText(shown.size() + " shown, " + pending + " pending approval");
    }

    private void change(ParticipantStatus newStatus, String verb, ParticipantStatus required) {
        int row = table.getSelectedRow();
        if (row < 0) {
            MessageUtil.error(this, "Please select a participant first.");
            return;
        }
        Participant p = shown.get(table.convertRowIndexToModel(row));
        if (p.getStatus() != required) {
            MessageUtil.error(this, "Only " + required + " participants can be " + (verb.endsWith("e") ? verb + "d" : verb + "ed")
                    + ".\n" + p.getCompany() + " is " + p.getStatus() + ".");
            return;
        }
        if (!MessageUtil.confirm(this, "Do you want to " + verb + " " + p.getCompany() + " (" + p.getRole() + ")?")) {
            return;
        }
        BackgroundTask.run(this, () -> new ParticipantDAO().updateStatus(p.getUserId(), newStatus), ok -> {
            MessageUtil.info(this, p.getCompany() + " is now " + newStatus + ".");
            load();
            onChange.run();
        });
    }
}
