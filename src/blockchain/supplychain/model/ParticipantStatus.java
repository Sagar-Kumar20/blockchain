package blockchain.supplychain.model;

/**
 * PENDING - registered, waiting for admin approval
 * ACTIVE  - approved, can take part in the supply chain
 * BLOCKED - suspended by the admin
 */
public enum ParticipantStatus {
    PENDING, ACTIVE, BLOCKED
}
