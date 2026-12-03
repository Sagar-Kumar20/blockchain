package blockchain.supplychain.exception;

public class ChainTamperedException extends SupplyChainException {

    private final int firstInvalidBlock;

    public ChainTamperedException(int firstInvalidBlock) {
        super("Blockchain integrity check FAILED at block #" + firstInvalidBlock + ".\n"
                + "New transactions are halted until the network administrator completes forensic recovery.");
        this.firstInvalidBlock = firstInvalidBlock;
    }

    public int getFirstInvalidBlock() {
        return firstInvalidBlock;
    }
}
