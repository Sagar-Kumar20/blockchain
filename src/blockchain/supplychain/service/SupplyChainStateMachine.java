package blockchain.supplychain.service;

import blockchain.supplychain.exception.InvalidStateTransitionException;
import blockchain.supplychain.exception.UnauthorizedActionException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.participant.Participant;

public final class SupplyChainStateMachine {

    private SupplyChainStateMachine() {
    }

    public static void validateCreate(Participant actor) throws UnauthorizedActionException {
        requireActive(actor);
        if (!actor.canCreateProducts()) {
            throw new UnauthorizedActionException("Only a Manufacturer can register new products. You are a " + actor.getRole() + ".");
        }
    }

    public static void validateShip(Participant sender, Product product, Participant receiver)
            throws UnauthorizedActionException, InvalidStateTransitionException {
        requireActive(sender);
        if (!sender.canShip()) {
            throw new UnauthorizedActionException("A " + sender.getRole() + " cannot ship products further.");
        }
        if (product.getCurrentOwnerId() != sender.getUserId()) {
            throw new UnauthorizedActionException("You do not hold product " + product.getProductId() + ".");
        }
        if (product.getStatus() == ProductStatus.IN_TRANSIT) {
            throw new InvalidStateTransitionException("Product " + product.getProductId() + " is already in transit.");
        }
        if (product.getStatus() == ProductStatus.SOLD) {
            throw new InvalidStateTransitionException("Product " + product.getProductId() + " has already been sold.");
        }
        if (receiver == null || !receiver.isActive()) {
            throw new UnauthorizedActionException("Receiver is missing or not an active participant.");
        }
        if (receiver.getRole() != sender.getAllowedReceiverRole()) {
            throw new UnauthorizedActionException("A " + sender.getRole() + " can only ship to a "
                    + sender.getAllowedReceiverRole() + ", not to a " + receiver.getRole() + ".");
        }
    }

    public static void validateReceive(Participant receiver, Product product)
            throws UnauthorizedActionException, InvalidStateTransitionException {
        requireActive(receiver);
        if (product.getStatus() != ProductStatus.IN_TRANSIT) {
            throw new InvalidStateTransitionException("Product " + product.getProductId() + " is not in transit.");
        }
        if (product.getPendingReceiverId() == null || product.getPendingReceiverId() != receiver.getUserId()) {
            throw new UnauthorizedActionException("Product " + product.getProductId() + " was not shipped to you.");
        }
    }

    public static void validateSell(Participant retailer, Product product)
            throws UnauthorizedActionException, InvalidStateTransitionException {
        requireActive(retailer);
        if (!retailer.canSellToConsumer()) {
            throw new UnauthorizedActionException("Only a Retailer can sell products to consumers.");
        }
        if (product.getCurrentOwnerId() != retailer.getUserId()) {
            throw new UnauthorizedActionException("You do not hold product " + product.getProductId() + ".");
        }
        if (product.getStatus() != ProductStatus.AT_RETAILER) {
            throw new InvalidStateTransitionException("Product " + product.getProductId()
                    + " is " + product.getStatus() + " and cannot be sold.");
        }
    }

    private static void requireActive(Participant p) throws UnauthorizedActionException {
        if (p == null || !p.isActive()) {
            throw new UnauthorizedActionException("Participant account is not active.");
        }
    }
}
