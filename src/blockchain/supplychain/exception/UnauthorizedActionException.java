package blockchain.supplychain.exception;

/** The user tried an action their role or ownership does not allow. */
public class UnauthorizedActionException extends SupplyChainException {

    public UnauthorizedActionException(String message) {
        super(message);
    }
}
