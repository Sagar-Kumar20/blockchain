package blockchain.supplychain.exception;

/** The user typed something invalid in a form. */
public class InvalidInputException extends SupplyChainException {

    public InvalidInputException(String message) {
        super(message);
    }
}
