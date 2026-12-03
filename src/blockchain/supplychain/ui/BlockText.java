package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.MiningResult;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import blockchain.supplychain.util.DateUtil;
import blockchain.supplychain.util.HashUtil;

final class BlockText {

    private BlockText() {
    }

    static String mined(Block b) {
        StringBuilder sb = new StringBuilder();
        sb.append("Block #").append(b.getIndex()).append(" was mined and added to the blockchain.\n\n");
        sb.append("Hash           : ").append(b.getHash()).append('\n');
        sb.append("Previous Hash  : ").append(b.getPreviousHash()).append('\n');
        sb.append("Nonce          : ").append(b.getNonce()).append('\n');
        MiningResult r = b.getMiningResult();
        if (r != null) {
            sb.append(String.format("Mining work    : %,d hashes in %,d ms using %d threads%n",
                    r.getAttempts(), r.getMillis(), r.getThreads()));
        }
        return sb.toString();
    }

    static String details(Block b, Block previous) {
        SupplyChainTransaction t = b.getTransaction();
        String recalculated = b.calculateHash();
        boolean link = b.getIndex() == 0 ? Block.GENESIS_PREVIOUS_HASH.equals(b.getPreviousHash())
                : previous != null && previous.getHash().equals(b.getPreviousHash());
        String sigCheck = t.getType() == TransactionType.GENESIS
                ? "N/A (Genesis)"
                : (t.hasSignature() && t.isSignatureValid() ? "PASS (ECDSA)" : "FAIL");

        StringBuilder sb = new StringBuilder();
        sb.append("BLOCK #").append(b.getIndex()).append('\n');
        sb.append("Timestamp      : ").append(DateUtil.format(b.getTimestampMs())).append('\n');
        sb.append("Event          : ").append(t.getType().getLabel()).append('\n');
        sb.append("Product ID     : ").append(t.getProductId() == null ? "-" : t.getProductId()).append('\n');
        sb.append("From           : ").append(t.getFromParty()).append('\n');
        sb.append("To             : ").append(t.getToParty()).append('\n');
        sb.append("Location       : ").append(t.getLocation()).append('\n');
        sb.append("Remarks        : ").append(t.getRemarks()).append('\n');
        sb.append("Signer Key     : ").append(t.hasSignature() ? HashUtil.shortHash(t.getSignerPublicKey()) : "-").append('\n');
        sb.append("Signature      : ").append(t.hasSignature() ? HashUtil.shortHash(t.getSignature()) : "-").append("\n\n");
        sb.append("Previous Hash  : ").append(b.getPreviousHash()).append('\n');
        sb.append("Stored Hash    : ").append(b.getHash()).append('\n');
        sb.append("Recalculated   : ").append(recalculated).append('\n');
        sb.append("Nonce          : ").append(b.getNonce()).append("   Difficulty: ").append(b.getDifficulty()).append("\n\n");
        sb.append("CHECKS\n");
        sb.append("  Data unchanged (hash match) : ").append(b.isHashValid() ? "PASS" : "FAIL").append('\n');
        sb.append("  Proof-of-work               : ").append(b.hasValidProofOfWork() ? "PASS" : "FAIL").append('\n');
        sb.append("  Linked to previous block    : ").append(link ? "PASS" : "FAIL").append('\n');
        sb.append("  Digital signature           : ").append(sigCheck).append('\n');
        return sb.toString();
    }
}
