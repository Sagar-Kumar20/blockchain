package blockchain.supplychain.blockchain;

/** What the miner found, and how much work it took. */
public final class MiningResult {

    private final long nonce;
    private final String hash;
    private final long attempts;
    private final long millis;
    private final int threads;

    public MiningResult(long nonce, String hash, long attempts, long millis, int threads) {
        this.nonce = nonce;
        this.hash = hash;
        this.attempts = attempts;
        this.millis = millis;
        this.threads = threads;
    }

    public long getNonce()    { return nonce; }
    public String getHash()   { return hash; }
    public long getAttempts() { return attempts; }
    public long getMillis()   { return millis; }
    public int getThreads()   { return threads; }
}
