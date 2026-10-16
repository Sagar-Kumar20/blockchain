package blockchain.supplychain.exception;

/** A database operation failed. The original SQLException is kept as the cause. */
public class DatabaseException extends SupplyChainException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
