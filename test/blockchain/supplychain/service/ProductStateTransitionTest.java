package blockchain.supplychain.service;

import blockchain.supplychain.exception.InvalidStateTransitionException;
import blockchain.supplychain.exception.UnauthorizedActionException;
import blockchain.supplychain.model.*;
import blockchain.supplychain.participant.*;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductStateTransitionTest {

    private final Participant mfg = new Manufacturer(1, "mfg1", "Alice", "Acme Mfg", "Pune", "a@m.com", "9876543210", ParticipantStatus.ACTIVE);
    private final Participant dist = new Distributor(2, "dist1", "Bob", "FastDist", "Mumbai", "b@d.com", "9876543211", ParticipantStatus.ACTIVE);
    private final Participant retail = new Retailer(3, "ret1", "Cara", "FreshMart", "Delhi", "c@r.com", "9876543212", ParticipantStatus.ACTIVE);
    private final Participant pendingMfg = new Manufacturer(4, "mfg2", "Dan", "PendingCo", "Pune", "d@m.com", "9876543213", ParticipantStatus.PENDING);

    private Product product(int ownerId, Role ownerRole, Integer pendingReceiverId, ProductStatus status) {
        return new Product("PRD-26-00001", "Vaccine", ProductCategory.PHARMACEUTICALS, "B-01",
                1, "Acme Mfg", ownerId, "Owner", ownerRole, pendingReceiverId, null, status, LocalDateTime.now());
    }

    @Test
    void rejectsNonManufacturerCreationAndInactiveUsers() {
        assertThrows(UnauthorizedActionException.class, () -> SupplyChainStateMachine.validateCreate(dist));
        assertThrows(UnauthorizedActionException.class, () -> SupplyChainStateMachine.validateCreate(retail));
        assertThrows(UnauthorizedActionException.class, () -> SupplyChainStateMachine.validateCreate(pendingMfg));
    }

    @Test
    void rejectsShippingInTransitOrSoldProducts() {
        Product inTransit = product(1, Role.MANUFACTURER, 2, ProductStatus.IN_TRANSIT);
        Product sold = product(3, Role.RETAILER, null, ProductStatus.SOLD);

        assertThrows(InvalidStateTransitionException.class,
                () -> SupplyChainStateMachine.validateShip(mfg, inTransit, dist));
        assertThrows(UnauthorizedActionException.class,
                () -> SupplyChainStateMachine.validateShip(retail, sold, dist));
    }

    @Test
    void enforcesRoleHierarchyOnShipping() {
        Product atMfg = product(1, Role.MANUFACTURER, null, ProductStatus.AT_MANUFACTURER);
        assertThrows(UnauthorizedActionException.class,
                () -> SupplyChainStateMachine.validateShip(mfg, atMfg, retail));
        assertDoesNotThrow(() -> SupplyChainStateMachine.validateShip(mfg, atMfg, dist));
    }

    @Test
    void rejectsReceivingNonTransitOrWrongAddressee() {
        Product atMfg = product(1, Role.MANUFACTURER, null, ProductStatus.AT_MANUFACTURER);
        Product toDist = product(1, Role.MANUFACTURER, 2, ProductStatus.IN_TRANSIT);

        assertThrows(InvalidStateTransitionException.class,
                () -> SupplyChainStateMachine.validateReceive(dist, atMfg));
        assertThrows(UnauthorizedActionException.class,
                () -> SupplyChainStateMachine.validateReceive(retail, toDist));
        assertDoesNotThrow(() -> SupplyChainStateMachine.validateReceive(dist, toDist));
    }

    @Test
    void rejectsSellingBeforeRetailerStage() {
        Product atDist = product(2, Role.DISTRIBUTOR, null, ProductStatus.AT_DISTRIBUTOR);
        Product inTransit = product(3, Role.RETAILER, 3, ProductStatus.IN_TRANSIT);

        assertThrows(UnauthorizedActionException.class,
                () -> SupplyChainStateMachine.validateSell(dist, atDist));
        assertThrows(InvalidStateTransitionException.class,
                () -> SupplyChainStateMachine.validateSell(retail, inTransit));
    }
}
