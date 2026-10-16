package blockchain.supplychain.ui;

import blockchain.supplychain.dao.BlockDAO;
import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import java.awt.Color;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Home screen for Manufacturers, Distributors and Retailers.
 * WHICH buttons appear is decided by asking the participant object
 * (canCreateProducts(), canShip(), canReceive(), canSellToConsumer()) -
 * one screen class serves all three roles thanks to POLYMORPHISM.
 */
public class ParticipantDashboard extends BaseFrame {

    private final Participant me;
    private final JLabel custodyValue, incomingValue, blocksValue;
    private final ClockLabel clock = new ClockLabel();

    public ParticipantDashboard(Participant me) {
        super(me.getRole() + " Dashboard", me.getWelcomeMessage(), 930, 540);
        this.me = me;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logout();
            }
        });
        clock.setBounds(630, 6, 280, 22);
        content.add(clock);

        JPanel card = UITheme.card();
        card.setBounds(30, 30, 300, 130);
        content.add(card);
        addLabel(card, "Company", 18, 12, 120, 20).setForeground(UITheme.MUTED);
        addValue(card, me.getCompany(), 18, 32, 270, 26).setFont(UITheme.font(Font.BOLD, 17));
        addLabel(card, me.getRole() + "  |  " + me.getLocation(), 18, 62, 270, 22);
        addLabel(card, "Contact: " + me.getFullName(), 18, 88, 270, 22).setForeground(UITheme.MUTED);

        custodyValue = statCard("Products I Hold", 345, UITheme.PRIMARY_LIGHT);
        // A manufacturer never receives, so it sees its outgoing shipments instead
        incomingValue = statCard(me.canReceive() ? "Incoming Shipments" : "Shipments In Transit", 525, UITheme.WARNING);
        blocksValue = statCard("Blocks on Ledger", 705, UITheme.PURPLE);

        // Build the button list from what THIS participant is allowed to do
        List<JButton> buttons = new ArrayList<>();
        if (me.canCreateProducts()) {
            buttons.add(action("Register Product", UITheme.PRIMARY_LIGHT,
                    () -> new RegisterProductFrame(me, this::refresh).setVisible(true)));
        }
        if (me.canShip()) {
            buttons.add(action("Ship Product", UITheme.WARNING,
                    () -> new ShipProductFrame(me, this::refresh).setVisible(true)));
        }
        if (me.canReceive()) {
            buttons.add(action("Receive Shipment", UITheme.ACCENT,
                    () -> new ReceiveProductFrame(me, this::refresh).setVisible(true)));
        }
        if (me.canSellToConsumer()) {
            buttons.add(action("Sell to Consumer", UITheme.SUCCESS,
                    () -> new SellProductFrame(me, this::refresh).setVisible(true)));
        }
        buttons.add(action("My Products", UITheme.PRIMARY_LIGHT, () -> new ProductListFrame(me).setVisible(true)));
        buttons.add(action("Track / Verify Product", UITheme.PURPLE, () -> new TrackProductFrame(null).setVisible(true)));
        buttons.add(action("Blockchain Explorer", UITheme.PRIMARY, () -> new BlockchainExplorerFrame().setVisible(true)));
        buttons.add(action("Change Password", UITheme.MUTED, () -> new ChangePasswordFrame(me).setVisible(true)));
        buttons.add(action("Logout", UITheme.DANGER, this::logout));

        for (int i = 0; i < buttons.size(); i++) {
            addButton(buttons.get(i), 30 + (i % 4) * 215, 185 + (i / 4) * 85, 200, 68);
        }
        refresh();
    }

    private JButton action(String text, Color color, Runnable onClick) {
        JButton b = UITheme.button(text, color);
        b.setFont(UITheme.font(Font.BOLD, 14));
        b.addActionListener(e -> onClick.run());
        return b;
    }

    private JLabel statCard(String title, int x, Color color) {
        JPanel card = UITheme.card();
        card.setBounds(x, 30, 165, 130);
        content.add(card);
        JPanel stripe = new JPanel();
        stripe.setBackground(color);
        stripe.setBounds(0, 0, 165, 6);
        card.add(stripe);
        addLabel(card, title, 14, 18, 150, 22).setForeground(UITheme.MUTED);
        JLabel value = addValue(card, "...", 14, 52, 150, 44);
        value.setFont(UITheme.font(Font.BOLD, 30));
        value.setForeground(color);
        return value;
    }

    /** Reloads the counters on a background thread. */
    public void refresh() {
        BackgroundTask.run(this, () -> {
            List<Product> held = new ProductDAO().findByOwner(me.getUserId());
            long inTransit = held.stream().filter(p -> p.getStatus() == ProductStatus.IN_TRANSIT).count();
            int incoming = me.canReceive() ? new ProductDAO().findIncoming(me.getUserId()).size() : (int) inTransit;
            return new int[] {held.size(), incoming, new BlockDAO().count()};
        }, n -> {
            custodyValue.setText(String.valueOf(n[0]));
            incomingValue.setText(String.valueOf(n[1]));
            blocksValue.setText(String.valueOf(n[2]));
        });
    }

    private void logout() {
        if (MessageUtil.confirm(this, "Do you want to logout?")) {
            clock.stop();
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
