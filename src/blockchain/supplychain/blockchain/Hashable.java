package blockchain.supplychain.blockchain;

/**
 * INTERFACE: anything whose integrity is protected by a hash.
 * isHashValid() is a DEFAULT method - it has a body, so implementing classes
 * get it for free.
 */
public interface Hashable {

    /** The hash that was stored when the object was created. */
    String getHash();

    /** Recalculates the hash from the CURRENT data. */
    String calculateHash();

    /** True if nobody changed the data after the hash was stored. */
    default boolean isHashValid() {
        return calculateHash().equals(getHash());
    }
}
