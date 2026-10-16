package blockchain.supplychain.participant;

import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.Role;

/** Creates products and ships them to distributors. */
public class Manufacturer extends Participant {

    public Manufacturer(int userId, String username, String fullName, String company,
                        String location, String email, String phone, ParticipantStatus status) {
        super(userId, username, fullName, company, location, email, phone, status);
    }

    @Override
    public Role getRole() {
        return Role.MANUFACTURER;
    }

    @Override
    public boolean canCreateProducts() {
        return true;
    }

    /** Manufacturers are the start of the chain - nobody ships to them. */
    @Override
    public boolean canReceive() {
        return false;
    }

    @Override
    public Role getAllowedReceiverRole() {
        return Role.DISTRIBUTOR;
    }

    @Override
    public ProductStatus getHeldStatus() {
        return ProductStatus.AT_MANUFACTURER;
    }
}
