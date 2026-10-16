package blockchain.supplychain.exception;

/** The product is not in the right state for this action (e.g. shipping a product that is already in transit). */
public class InvalidStateTransitionException extends SupplyChainException {

    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
