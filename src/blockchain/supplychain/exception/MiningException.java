package blockchain.supplychain.exception;

/** Mining (proof-of-work) could not be completed, e.g. the thread was interrupted. */
public class MiningException extends SupplyChainException {

    public MiningException(String message, Throwable cause) {
        super(message, cause);
    }
}
