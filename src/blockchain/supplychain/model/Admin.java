package blockchain.supplychain.model;

/** Network administrator: approves participants and audits the blockchain. */
public class Admin extends Person {

    public Admin(int userId, String username, String fullName) {
        super(userId, username, fullName);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String getWelcomeMessage() {
        return "Network Admin - Welcome, " + getFullName();
    }
}
