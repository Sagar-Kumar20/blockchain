package blockchain.supplychain.participant;

import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.Person;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.Role;

/**
 * ABSTRACT parent of Manufacturer, Distributor and Retailer.
 *
 * Each child answers the same questions differently (POLYMORPHISM):
 *   - who am I allowed to ship to?         getAllowedReceiverRole()
 *   - can I create new products?           canCreateProducts()
 *   - can I sell to the final consumer?    canSellToConsumer()
 *   - what status does a product get when I hold it?  getHeldStatus()
 *
 * The service layer only calls these methods - it never checks
 * "if role == MANUFACTURER ..." itself.
 */
public abstract class Participant extends Person {

    private final String company;
    private final String location;
    private final String email;
    private final String phone;
    private ParticipantStatus status;

    protected Participant(int userId, String username, String fullName, String company,
                          String location, String email, String phone, ParticipantStatus status) {
        super(userId, username, fullName);
        this.company = company;
        this.location = location;
        this.email = email;
        this.phone = phone;
        this.status = status;
    }

    // ---------- rules each participant type must define ----------

    /** The role this participant may ship products to, or null if it cannot ship. */
    public abstract Role getAllowedReceiverRole();

    /** Status a product gets when this participant receives it. */
    public abstract ProductStatus getHeldStatus();

    // ---------- defaults that some children override ----------

    public boolean canCreateProducts() {
        return false;
    }

    public boolean canSellToConsumer() {
        return false;
    }

    /** Can products be shipped TO this participant? Manufacturers override this. */
    public boolean canReceive() {
        return true;
    }

    public final boolean canShip() {
        return getAllowedReceiverRole() != null;
    }

    public boolean isActive() {
        return status == ParticipantStatus.ACTIVE;
    }

    @Override
    public String getWelcomeMessage() {
        return getRole() + " Portal - Welcome, " + getFullName() + " (" + company + ")";
    }

    public String getCompany()            { return company; }
    public String getLocation()           { return location; }
    public String getEmail()              { return email; }
    public String getPhone()              { return phone; }
    public ParticipantStatus getStatus()  { return status; }

    public void setStatus(ParticipantStatus status) { this.status = status; }

    /** Shown inside dropdowns, e.g. "FreshMart (Retailer) - Delhi". */
    @Override
    public String toString() {
        return company + " (" + getRole() + ") - " + location;
    }
}
