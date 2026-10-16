package blockchain.supplychain.ui;

import blockchain.supplychain.dao.UserDAO;
import blockchain.supplychain.exception.InvalidInputException;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.model.Role;
import blockchain.supplychain.util.BackgroundTask;
import blockchain.supplychain.util.MessageUtil;
import blockchain.supplychain.util.Validator;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Sign-up form for Manufacturers, Distributors and Retailers (approved later by the admin). */
public class RegisterFrame extends BaseFrame implements ActionListener {

    private final JComboBox<Role> role = new JComboBox<>(Role.participantRoles());
    private final JTextField fullName, company, location, email, phone, username;
    private final JPasswordField password, confirm;
    private final JLabel roleHint;
    private final JButton submit, back;

    public RegisterFrame() {
        super("Join the Network", "Register your business as a supply-chain participant", 640, 660);
        int lx = 45, fx = 230, fw = 340, y = 20, step = 44;
        addLabel("Register As", lx, y, 170, 30);
        place(role, fx, y, fw, 30);
        y += 32;
        roleHint = addHint("", fx, y, fw);
        role.addActionListener(e -> updateHint());
        updateHint();
        y += 24;
        addLabel("Your Full Name", lx, y, 170, 30);    fullName = addTextField(fx, y, fw, 30); y += step;
        addLabel("Company / Business", lx, y, 170, 30); company = addTextField(fx, y, fw, 30); y += step;
        addLabel("City / Location", lx, y, 170, 30);   location = addTextField(fx, y, fw, 30); y += step;
        addLabel("Email", lx, y, 170, 30);             email = addTextField(fx, y, fw, 30); y += step;
        addLabel("Mobile Number", lx, y, 170, 30);     phone = addTextField(fx, y, fw, 30); y += step;
        addLabel("Choose Username", lx, y, 170, 30);   username = addTextField(fx, y, fw, 30); y += step;
        addLabel("Password", lx, y, 170, 30);          password = addPasswordField(fx, y, fw, 30); y += step;
        addLabel("Confirm Password", lx, y, 170, 30);  confirm = addPasswordField(fx, y, fw, 30); y += 34;
        addHint("min 6 characters, with a letter and a digit", fx, y, fw);
        y += 30;
        submit = addButton(UITheme.accentButton("Register"), fx, y, 165, 38);
        back = addButton(UITheme.greyButton("Back to Login"), fx + 175, y, 165, 38);
        submit.addActionListener(this);
        back.addActionListener(this);
        getRootPane().setDefaultButton(submit);
    }

    private void updateHint() {
        switch ((Role) role.getSelectedItem()) {
            case MANUFACTURER: roleHint.setText("Creates products and ships them to distributors"); break;
            case DISTRIBUTOR:  roleHint.setText("Receives from manufacturers, ships to retailers"); break;
            default:           roleHint.setText("Receives from distributors, sells to consumers"); break;
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == back) {
            dispose();
            LoginFrame.open();
            return;
        }
        try {
            Role r = (Role) role.getSelectedItem();
            String name = Validator.personName("Full Name", fullName.getText());
            String comp = Validator.requireText("Company", company.getText(), 80);
            String loc = Validator.requireText("Location", location.getText(), 80);
            String mail = Validator.email(email.getText());
            String mob = Validator.phone(phone.getText());
            String user = Validator.username(username.getText());
            String pass = Validator.password(new String(password.getPassword()));
            if (!pass.equals(new String(confirm.getPassword()))) {
                throw new InvalidInputException("Password and Confirm Password do not match.");
            }
            submit.setEnabled(false);
            BackgroundTask.run(this,
                    () -> new UserDAO().registerParticipant(r, user, pass, name, comp, loc, mail, mob),
                    id -> {
                        MessageUtil.info(this, "Registration successful!\n\nParticipant ID : " + id
                                + "\nRole           : " + r + "\nUsername       : " + user
                                + "\n\nYour account is PENDING. You can log in after the network admin approves it.");
                        dispose();
                        LoginFrame.open();
                    },
                    () -> submit.setEnabled(true));
        } catch (SupplyChainException ex) {
            MessageUtil.error(this, ex.getMessage());
        }
    }
}
