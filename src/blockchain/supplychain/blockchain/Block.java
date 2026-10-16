package blockchain.supplychain.blockchain;

import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.util.HashUtil;

/**
 * ONE BLOCK of the blockchain.
 *
 *   index         position in the chain (genesis = 0)
 *   timestampMs   when it was created
 *   previousHash  hash of the block before it  <-- this is the "chain"
 *   transaction   the supply-chain event (product, from, to, location ...)
 *   nonce         the number found by mining (proof-of-work)
 *   hash          SHA-256 of everything above
 *
 * If anyone edits the transaction, calculateHash() no longer equals the
 * stored hash. If they also recompute the hash, the NEXT block's
 * previousHash stops matching - so tampering is always detected.
 */
public class Block implements Hashable {

    public static final String GENESIS_PREVIOUS_HASH = "0";

    private final int index;
    private final long timestampMs;
    private final String previousHash;
    private final int difficulty;
    private final SupplyChainTransaction transaction;
    private final long nonce;
    private final String hash;

    /** Statistics of the mining run that produced this block (not stored in the DB). */
    private transient MiningResult miningResult;

    public Block(int index, long timestampMs, String previousHash, int difficulty,
                 SupplyChainTransaction transaction, long nonce, String hash) {
        this.index = index;
        this.timestampMs = timestampMs;
        this.previousHash = previousHash;
        this.difficulty = difficulty;
        this.transaction = transaction;
        this.nonce = nonce;
        this.hash = hash;
    }

    /** Everything that is hashed, except the nonce, split around it for fast mining. */
    String headerBeforeNonce() {
        return index + "|" + timestampMs + "|" + previousHash + "|";
    }

    String headerAfterNonce() {
        return "|" + difficulty + "|" + transaction.toHashData();
    }

    /** Hash for a given nonce - used by the miner while searching. */
    static String hashFor(String before, long nonce, String after) {
        return HashUtil.sha256(before + nonce + after);
    }

    @Override
    public String calculateHash() {
        return hashFor(headerBeforeNonce(), nonce, headerAfterNonce());
    }

    @Override
    public String getHash() {
        return hash;
    }

    /** Proof-of-work check: the hash must start with 'difficulty' zeros. */
    public boolean hasValidProofOfWork() {
        return hash != null && hash.startsWith(targetPrefix(difficulty));
    }

    public static String targetPrefix(int difficulty) {
        return "0".repeat(difficulty);
    }

    public int getIndex()                         { return index; }
    public long getTimestampMs()                  { return timestampMs; }
    public String getPreviousHash()               { return previousHash; }
    public int getDifficulty()                    { return difficulty; }
    public SupplyChainTransaction getTransaction() { return transaction; }
    public long getNonce()                        { return nonce; }
    public MiningResult getMiningResult()         { return miningResult; }

    void setMiningResult(MiningResult miningResult) {
        this.miningResult = miningResult;
    }
}
