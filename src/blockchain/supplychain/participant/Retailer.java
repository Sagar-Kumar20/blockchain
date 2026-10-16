package blockchain.supplychain.participant;

import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.Role;

/** Receives products from distributors and sells them to consumers. */
public class Retailer extends Participant {

    public Retailer(int userId, String username, String fullName, String company,
                    String location, String email, String phone, ParticipantStatus status) {
        super(userId, username, fullName, company, location, email, phone, status);
    }

    @Override
    public Role getRole() {
        return Role.RETAILER;
    }

    /** A retailer is the last business in the chain - it does not ship further. */
    @Override
    public Role getAllowedReceiverRole() {
        return null;
    }

    @Override
    public boolean canSellToConsumer() {
        return true;
    }

    @Override
    public ProductStatus getHeldStatus() {
        return ProductStatus.AT_RETAILER;
    }
}
