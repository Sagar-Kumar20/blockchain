package blockchain.supplychain.exception;

/**
 * Parent of every custom exception in this project (a CHECKED exception).
 * The UI can handle every expected problem with one catch (SupplyChainException e).
 */
public class SupplyChainException extends Exception {

    public SupplyChainException(String message) {
        super(message);
    }

    public SupplyChainException(String message, Throwable cause) {
        super(message, cause);
    }
}
