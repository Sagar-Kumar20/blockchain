package blockchain.supplychain.participant;

import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.Role;

/**
 * FACTORY: builds the correct child class from a role.
 * The return type is the parent (Participant), so callers never need to know
 * which child they received.
 */
public final class ParticipantFactory {

    private ParticipantFactory() {
    }

    public static Participant create(Role role, int userId, String username, String fullName, String company,
                                     String location, String email, String phone, ParticipantStatus status) {
        switch (role) {
            case MANUFACTURER:
                return new Manufacturer(userId, username, fullName, company, location, email, phone, status);
            case DISTRIBUTOR:
                return new Distributor(userId, username, fullName, company, location, email, phone, status);
            case RETAILER:
                return new Retailer(userId, username, fullName, company, location, email, phone, status);
            default:
                throw new IllegalArgumentException(role + " is not a supply-chain participant role.");
        }
    }
}
