package blockchain.supplychain.exception;

/**
 * Thrown when the ledger fails its integrity check. New blocks are refused
 * until the admin restores the tampered data - you must never build on top
 * of a broken chain.
 */
public class ChainTamperedException extends SupplyChainException {

    private final int firstInvalidBlock;

    public ChainTamperedException(int firstInvalidBlock) {
        super("Blockchain integrity check FAILED at block #" + firstInvalidBlock + ".\n"
                + "The ledger has been tampered with, so new transactions are blocked.\n"
                + "Ask the admin to restore the ledger (Tamper Simulator > Restore).");
        this.firstInvalidBlock = firstInvalidBlock;
    }

    public int getFirstInvalidBlock() {
        return firstInvalidBlock;
    }
}
