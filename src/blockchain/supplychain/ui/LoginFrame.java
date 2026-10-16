package blockchain.supplychain.ui;

import blockchain.supplychain.dao.UserDAO;
import blockchain.supplychain.model.Admin;
import blockchain.supplychain.model.Person;
import blockchain.supplychain.model.Role;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Login for the admin and all participants, plus public product verification. */
public class LoginFrame extends BaseFrame implements ActionListener {

    private final JComboBox<Role> role = new JComboBox<>(Role.values());   // generic Swing component
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JButton login, exit, register, verify;

    public LoginFrame() {
        super("Supply Chain Login", "Sign in to the blockchain network", 580, 520);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel card = UITheme.card();
        card.setBounds(55, 22, 455, 270);
        content.add(card);

        addValue(card, "Login As", 30, 25, 110, 30);
        role.setFont(UITheme.font(Font.PLAIN, 14));
        role.setBounds(150, 25, 265, 30);
        card.add(role);
        addValue(card, "Username", 30, 75, 110, 30);
        username.setFont(UITheme.font(Font.PLAIN, 14));
        username.setBounds(150, 75, 265, 30);
        card.add(username);
        addValue(card, "Password", 30, 125, 110, 30);
        password.setFont(UITheme.font(Font.PLAIN, 14));
        password.setBounds(150, 125, 265, 30);
        card.add(password);

        login = UITheme.primaryButton("Login");
        login.setBounds(150, 180, 128, 38);
        card.add(login);
        exit = UITheme.greyButton("Exit");
        exit.setBounds(287, 180, 128, 38);
        card.add(exit);
        JLabel hint = addLabel(card, "Default admin:  admin / admin123  (Login As: Admin)", 30, 232, 400, 22);
        hint.setFont(UITheme.font(Font.ITALIC, 12));
        hint.setForeground(UITheme.MUTED);

        register = addButton(UITheme.accentButton("Register as Participant"), 55, 305, 222, 40);
        verify = addButton(UITheme.button("Verify a Product", UITheme.PURPLE), 288, 305, 222, 40);
        JLabel note = addLabel("Customers can verify any product's origin without logging in.", 55, 352, 460, 22);
        note.setFont(UITheme.font(Font.ITALIC, 12));
        note.setForeground(UITheme.MUTED);

        for (JButton b : new JButton[] {login, exit, register, verify}) {
            b.addActionListener(this);
        }
        getRootPane().setDefaultButton(login);       // Enter key = Login
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        if (src == exit) {
            System.exit(0);
        } else if (src == register) {
            dispose();
            new RegisterFrame().setVisible(true);
        } else if (src == verify) {
            new TrackProductFrame(null).setVisible(true);
        } else if (src == login) {
            doLogin();
        }
    }

    private void doLogin() {
        String user = username.getText().trim();
        String pass = new String(password.getPassword());
        Role selected = (Role) role.getSelectedItem();
        if (user.isEmpty() || pass.isEmpty()) {
            MessageUtil.error(this, "Please enter your username and password.");
            return;
        }
        login.setEnabled(false);
        login.setText("Checking...");
        BackgroundTask.run(this, () -> new UserDAO().authenticate(user, pass, selected), (Person person) -> {
            dispose();
            // Same variable type (Person), different real object -> different dashboard
            if (person instanceof Admin) {
                new AdminDashboard((Admin) person).setVisible(true);
            } else {
                new ParticipantDashboard((Participant) person).setVisible(true);
            }
        }, () -> {
            login.setEnabled(true);
            login.setText("Login");
            password.setText("");
        });
    }

    public static void open() {
        new LoginFrame().setVisible(true);
    }
}
