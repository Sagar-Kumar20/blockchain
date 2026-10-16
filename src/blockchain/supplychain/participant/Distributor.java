package blockchain.supplychain.participant;

import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.Role;

/** Receives products from manufacturers and ships them to retailers. */
public class Distributor extends Participant {

    public Distributor(int userId, String username, String fullName, String company,
                       String location, String email, String phone, ParticipantStatus status) {
        super(userId, username, fullName, company, location, email, phone, status);
    }

    @Override
    public Role getRole() {
        return Role.DISTRIBUTOR;
    }

    @Override
    public Role getAllowedReceiverRole() {
        return Role.RETAILER;
    }

    @Override
    public ProductStatus getHeldStatus() {
        return ProductStatus.AT_DISTRIBUTOR;
    }
}
