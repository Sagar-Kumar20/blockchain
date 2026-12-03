package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.config.AppConfig;
import blockchain.supplychain.dao.ReportDAO;
import blockchain.supplychain.model.Admin;
import blockchain.supplychain.model.DashboardStats;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.service.BlockchainService;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import java.awt.Color;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class AdminDashboard extends BaseFrame {

    private static final int AUDIT_SECONDS = 30;

    private final Admin admin;
    private final JLabel participantsValue, pendingValue, productsValue, blocksValue, breakdown;
    private final JPanel ledgerBanner;
    private final JLabel ledgerTitle, ledgerText;
    private final ClockLabel clock = new ClockLabel();
    private final ScheduledExecutorService auditor;

    public AdminDashboard(Admin admin) {
        super("Network Admin Dashboard", admin.getWelcomeMessage(), 930, 600);
        this.admin = admin;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logout();
            }
        });
        clock.setBounds(630, 6, 280, 22);
        content.add(clock);

        participantsValue = statCard("Participants", 30, UITheme.PRIMARY_LIGHT);
        pendingValue = statCard("Pending Approvals", 245, UITheme.WARNING);
        productsValue = statCard("Products Tracked", 460, UITheme.ACCENT);
        blocksValue = statCard("Blocks on Ledger", 675, UITheme.PURPLE);

        ledgerBanner = new JPanel(null);
        ledgerBanner.setBounds(30, 152, 855, 58);
        ledgerBanner.setBackground(UITheme.BORDER);
        content.add(ledgerBanner);
        ledgerTitle = addValue(ledgerBanner, "Auditing the ledger...", 16, 6, 820, 24);
        ledgerTitle.setFont(UITheme.font(Font.BOLD, 16));
        ledgerText = addLabel(ledgerBanner, "", 16, 30, 830, 22);
        breakdown = addLabel("", 30, 214, 855, 22);
        breakdown.setForeground(UITheme.MUTED);
        breakdown.setFont(UITheme.font(Font.PLAIN, 13));

        List<JButton> buttons = new ArrayList<>();
        buttons.add(action("Manage Participants", UITheme.PRIMARY_LIGHT, () -> new ManageParticipantsFrame(this::refresh).setVisible(true)));
        buttons.add(action("Blockchain Explorer", UITheme.PRIMARY, () -> new BlockchainExplorerFrame().setVisible(true)));
        buttons.add(action("All Products", UITheme.ACCENT, () -> new AllProductsFrame().setVisible(true)));
        buttons.add(action("Track / Verify Product", UITheme.PURPLE, () -> new TrackProductFrame(null).setVisible(true)));
        if (AppConfig.isTamperSimulatorEnabled()) {
            buttons.add(action("Tamper Simulator (DEV)", UITheme.DANGER, this::openDevTamperSimulator));
        }
        buttons.add(action("Audit Ledger Now", UITheme.SUCCESS, this::runAudit));
        buttons.add(action("Change Password", UITheme.MUTED, () -> new ChangePasswordFrame(admin).setVisible(true)));
        buttons.add(action("Logout", UITheme.DANGER, this::logout));

        for (int i = 0; i < buttons.size(); i++) {
            addButton(buttons.get(i), 30 + (i % 4) * 215, 250 + (i / 4) * 85, 200, 68);
        }
        JLabel info = addLabel("The ledger is re-validated automatically every " + AUDIT_SECONDS
                + " seconds on a background thread (ScheduledExecutorService).", 30, 425, 855, 22);
        info.setFont(UITheme.font(Font.ITALIC, 12));
        info.setForeground(UITheme.MUTED);

        auditor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ledger-auditor");
            t.setDaemon(true);
            return t;
        });
        auditor.scheduleAtFixedRate(this::auditInBackground, 0, AUDIT_SECONDS, TimeUnit.SECONDS);
        refresh();
    }

    private void openDevTamperSimulator() {
        try {
            Class<?> clazz = Class.forName("blockchain.supplychain.ui.TamperSimulatorFrame");
            JFrame frame = (JFrame) clazz.getConstructor(Runnable.class).newInstance((Runnable) this::runAudit);
            frame.setVisible(true);
        } catch (ReflectiveOperationException e) {
            MessageUtil.error(this, "Tamper Simulator is excluded from production builds.");
        }
    }

    private JButton action(String text, Color color, Runnable onClick) {
        JButton b = UITheme.button(text, color);
        b.setFont(UITheme.font(Font.BOLD, 14));
        b.addActionListener(e -> onClick.run());
        return b;
    }

    private JLabel statCard(String title, int x, Color color) {
        JPanel card = UITheme.card();
        card.setBounds(x, 30, 200, 110);
        content.add(card);
        JPanel stripe = new JPanel();
        stripe.setBackground(color);
        stripe.setBounds(0, 0, 200, 6);
        card.add(stripe);
        addLabel(card, title, 15, 16, 180, 22).setForeground(UITheme.MUTED);
        JLabel value = addValue(card, "...", 15, 46, 180, 44);
        value.setFont(UITheme.font(Font.BOLD, 30));
        value.setForeground(color);
        return value;
    }

    public void refresh() {
        BackgroundTask.run(this, () -> new ReportDAO().getStats(), (DashboardStats s) -> {
            participantsValue.setText(String.valueOf(s.getParticipants()));
            pendingValue.setText(String.valueOf(s.getPendingApprovals()));
            productsValue.setText(String.valueOf(s.getProducts()));
            blocksValue.setText(String.valueOf(s.getBlocks()));
            StringBuilder sb = new StringBuilder("Products by status:   ");
            for (Map.Entry<ProductStatus, Integer> e : s.getProductsByStatus().entrySet()) {
                sb.append(e.getKey().getLabel()).append(": ").append(e.getValue()).append("     ");
            }
            breakdown.setText(sb.toString());
        });
    }

    private void auditInBackground() {
        try {
            ValidationReport r = new BlockchainService().validateChain();
            SwingUtilities.invokeLater(() -> showAudit(r));
        } catch (Exception e) {
            SwingUtilities.invokeLater(() -> {
                ledgerBanner.setBackground(UITheme.MUTED);
                ledgerTitle.setForeground(Color.WHITE);
                ledgerTitle.setText("Ledger audit could not run");
                ledgerText.setForeground(Color.WHITE);
                ledgerText.setText(e.getMessage());
            });
        }
    }

    private void runAudit() {
        auditor.execute(this::auditInBackground);
        refresh();
    }

    private void showAudit(ValidationReport r) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
        ledgerTitle.setForeground(Color.WHITE);
        ledgerText.setForeground(Color.WHITE);
        if (r.isValid()) {
            ledgerBanner.setBackground(UITheme.SUCCESS);
            ledgerTitle.setText("LEDGER VALID - all " + r.getBlocksChecked() + " blocks verified");
            ledgerText.setText("Checked by " + r.getThreads() + " threads in " + r.getMillis() + " ms   |   last audit " + time);
        } else {
            ledgerBanner.setBackground(UITheme.DANGER);
            ledgerTitle.setText("TAMPERING DETECTED - first invalid block #" + r.getFirstInvalidBlock());
            ledgerText.setText("Invalid blocks: " + r.getInvalidBlocks() + "   |   new transactions are blocked   |   last audit " + time);
        }
    }

    @Override
    public void dispose() {
        auditor.shutdownNow();
        clock.stop();
        super.dispose();
    }

    private void logout() {
        if (MessageUtil.confirm(this, "Do you want to logout?")) {
            for (Window w : Window.getWindows()) {
                if (w != this && w.isDisplayable() && !(w instanceof LoginFrame)) {
                    w.dispose();
                }
            }
            dispose();
            LoginFrame.open();
        }
    }
}
