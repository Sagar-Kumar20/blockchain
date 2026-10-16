package blockchain.supplychain.model;

/**
 * The four kinds of users. ADMIN runs the network; the other three are
 * supply-chain PARTICIPANTS. An ENUM is a fixed set of named constants
 * that can also have fields and methods.
 */
public enum Role {
    ADMIN("Admin"),
    MANUFACTURER("Manufacturer"),
    DISTRIBUTOR("Distributor"),
    RETAILER("Retailer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isParticipant() {
        return this != ADMIN;
    }

    /** Only the participant roles - used by the registration form. */
    public static Role[] participantRoles() {
        return new Role[] {MANUFACTURER, DISTRIBUTOR, RETAILER};
    }

    @Override
    public String toString() {
        return label;
    }
}
