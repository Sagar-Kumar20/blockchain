package blockchain.supplychain.service;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ChainValidator;
import blockchain.supplychain.blockchain.ParallelMiner;
import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.dao.BlockDAO;
import blockchain.supplychain.dao.ParticipantDAO;
import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.ChainTamperedException;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.InvalidStateTransitionException;
import blockchain.supplychain.exception.ProductNotFoundException;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.exception.UnauthorizedActionException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductCategory;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import blockchain.supplychain.participant.Participant;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The heart of the system: every supply-chain event becomes a mined block.
 *
 * SAFETY - three layers:
 *   1. PRODUCT LOCK (Java)  synchronized (ProductLockManager.lockFor(id))
 *        two users can not change the same product at the same time
 *   2. CHAIN LOCK  (Java)   synchronized (CHAIN_LOCK)
 *        only one block is mined and added at a time, so the chain never forks
 *   3. DATABASE TRANSACTION  FOR UPDATE row locks + commit / rollback
 *        product update and new block are saved together, or not at all
 *
 * Locks are ALWAYS taken in the same order (product first, then chain),
 * which makes a deadlock impossible.
 */
public class BlockchainService {

    private static final Object CHAIN_LOCK = new Object();

    /** IDs handed out but maybe not saved yet (thread-safe Set). */
    private static final Set<String> RESERVED_IDS = Collections.synchronizedSet(new HashSet<>());

    private final BlockDAO blockDAO = new BlockDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final ParticipantDAO participantDAO = new ParticipantDAO();

    // ================================================================ genesis

    /** Creates block #0 the first time the program runs on a new database. */
    public Block ensureGenesis() throws SupplyChainException {
        synchronized (CHAIN_LOCK) {
            return inTransaction(con -> {
                BlockDAO.ChainTip tip = blockDAO.lockTip(con);
                if (tip.lastIndex >= 0) {
                    return null;                                  // already exists
                }
                SupplyChainTransaction genesis = new SupplyChainTransaction(null, TransactionType.GENESIS,
                        null, "SYSTEM", null, "NETWORK", "Origin", "Genesis block of the supply-chain ledger");
                Block block = ParallelMiner.mine(0, System.currentTimeMillis(), Block.GENESIS_PREVIOUS_HASH, genesis);
                blockDAO.insert(con, block);
                blockDAO.updateTip(con, 0, block.getHash());
                return block;
            });
        }
    }

    // ================================================================ register product

    public Block registerProduct(Participant manufacturer, String name, ProductCategory category,
                                 String batchNo, String location, String remarks) throws SupplyChainException {
        requireActive(manufacturer);
        if (!manufacturer.canCreateProducts()) {                  // polymorphism decides
            throw new UnauthorizedActionException("Only a Manufacturer can register new products. You are a "
                    + manufacturer.getRole() + ".");
        }
        String productId = ProductIdGenerator.next(RESERVED_IDS);
        try {
            synchronized (CHAIN_LOCK) {
                return inTransaction(con -> {
                    productDAO.insert(con, productId, name, category, batchNo, manufacturer.getUserId(),
                            manufacturer.getHeldStatus());
                    return appendBlock(con, new SupplyChainTransaction(productId, TransactionType.CREATED,
                            manufacturer.getUserId(), manufacturer.getCompany(),
                            manufacturer.getUserId(), manufacturer.getCompany(), location,
                            joinRemarks("Batch " + batchNo + " | " + name, remarks)));
                });
            }
        } finally {
            RESERVED_IDS.remove(productId);
        }
    }

    // ================================================================ ship

    public Block shipProduct(Participant sender, String productId, int receiverId, String location, String remarks)
            throws SupplyChainException {
        requireActive(sender);
        if (!sender.canShip()) {
            throw new UnauthorizedActionException("A " + sender.getRole()
                    + " cannot ship products further. Retailers sell to consumers instead.");
        }
        synchronized (ProductLockManager.lockFor(productId)) {
            synchronized (CHAIN_LOCK) {
                return inTransaction(con -> {
                    Product p = lockProduct(con, productId);
                    if (p.getCurrentOwnerId() != sender.getUserId()) {
                        throw new UnauthorizedActionException("You do not hold product " + productId
                                + ". It is currently with " + p.getCurrentOwnerName() + ".");
                    }
                    if (p.getStatus() == ProductStatus.IN_TRANSIT) {
                        throw new InvalidStateTransitionException("Product " + productId
                                + " is already in transit to " + p.getPendingReceiverName() + ".");
                    }
                    if (p.getStatus() == ProductStatus.SOLD) {
                        throw new InvalidStateTransitionException("Product " + productId + " has already been sold.");
                    }
                    Participant receiver = participantDAO.findById(con, receiverId)
                            .orElseThrow(() -> new UnauthorizedActionException("Receiver not found."));
                    if (!receiver.isActive()) {
                        throw new UnauthorizedActionException(receiver.getCompany() + " is not an active participant.");
                    }
                    if (receiver.getRole() != sender.getAllowedReceiverRole()) {
                        throw new UnauthorizedActionException("A " + sender.getRole() + " can only ship to a "
                                + sender.getAllowedReceiverRole() + ", not to a " + receiver.getRole() + ".");
                    }
                    productDAO.updateCustody(con, productId, sender.getUserId(), receiver.getUserId(),
                            ProductStatus.IN_TRANSIT);
                    return appendBlock(con, new SupplyChainTransaction(productId, TransactionType.SHIPPED,
                            sender.getUserId(), sender.getCompany(), receiver.getUserId(), receiver.getCompany(),
                            location, remarks));
                });
            }
        }
    }

    // ================================================================ receive

    public Block receiveProduct(Participant receiver, String productId, String location, String remarks)
            throws SupplyChainException {
        requireActive(receiver);
        synchronized (ProductLockManager.lockFor(productId)) {
            synchronized (CHAIN_LOCK) {
                return inTransaction(con -> {
                    Product p = lockProduct(con, productId);
                    if (p.getStatus() != ProductStatus.IN_TRANSIT) {
                        throw new InvalidStateTransitionException("Product " + productId + " is not in transit.");
                    }
                    if (p.getPendingReceiverId() == null || p.getPendingReceiverId() != receiver.getUserId()) {
                        throw new UnauthorizedActionException("Product " + productId
                                + " was not shipped to you. It is addressed to " + p.getPendingReceiverName() + ".");
                    }
                    productDAO.updateCustody(con, productId, receiver.getUserId(), null, receiver.getHeldStatus());
                    return appendBlock(con, new SupplyChainTransaction(productId, TransactionType.RECEIVED,
                            p.getCurrentOwnerId(), p.getCurrentOwnerName(), receiver.getUserId(), receiver.getCompany(),
                            location, remarks));
                });
            }
        }
    }

    // ================================================================ sell

    public Block sellProduct(Participant retailer, String productId, String customerName, String location,
                             String remarks) throws SupplyChainException {
        requireActive(retailer);
        if (!retailer.canSellToConsumer()) {                      // polymorphism decides
            throw new UnauthorizedActionException("Only a Retailer can sell products to consumers.");
        }
        synchronized (ProductLockManager.lockFor(productId)) {
            synchronized (CHAIN_LOCK) {
                return inTransaction(con -> {
                    Product p = lockProduct(con, productId);
                    if (p.getCurrentOwnerId() != retailer.getUserId()) {
                        throw new UnauthorizedActionException("You do not hold product " + productId + ".");
                    }
                    if (p.getStatus() != ProductStatus.AT_RETAILER) {
                        throw new InvalidStateTransitionException("Product " + productId + " is " + p.getStatus()
                                + " and cannot be sold.");
                    }
                    productDAO.updateCustody(con, productId, retailer.getUserId(), null, ProductStatus.SOLD);
                    return appendBlock(con, new SupplyChainTransaction(productId, TransactionType.SOLD,
                            retailer.getUserId(), retailer.getCompany(), null, "Consumer: " + customerName,
                            location, remarks));
                });
            }
        }
    }

    // ================================================================ validation

    /** Loads the whole chain and checks it with several threads. */
    public ValidationReport validateChain() throws DatabaseException {
        return ChainValidator.validate(blockDAO.findAll());
    }

    public ProductVerification verifyProduct(String productId) throws SupplyChainException {
        Product product = productDAO.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        List<Block> history = blockDAO.findByProduct(productId);
        return new ProductVerification(product, history, validateChain());
    }

    // ================================================================ helpers

    /**
     * Adds one block to the chain. Must be called while holding CHAIN_LOCK and
     * inside a transaction. The chain is validated first - nobody may build on
     * top of a tampered ledger.
     */
    private Block appendBlock(Connection con, SupplyChainTransaction tx) throws SupplyChainException, SQLException {
        BlockDAO.ChainTip tip = blockDAO.lockTip(con);
        if (tip.lastIndex < 0) {
            throw new DatabaseException("The blockchain has no genesis block. Restart the application.");
        }
        ValidationReport report = ChainValidator.validate(blockDAO.findAll(con));
        if (!report.isValid()) {
            throw new ChainTamperedException(report.getFirstInvalidBlock());
        }
        Block block = ParallelMiner.mine(tip.lastIndex + 1, System.currentTimeMillis(), tip.lastHash, tx);
        blockDAO.insert(con, block);
        blockDAO.updateTip(con, block.getIndex(), block.getHash());
        return block;
    }

    private Product lockProduct(Connection con, String productId) throws SQLException, ProductNotFoundException {
        return productDAO.lockAndFind(con, productId).orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private static void requireActive(Participant p) throws UnauthorizedActionException {
        if (!p.isActive()) {
            throw new UnauthorizedActionException("Your account is " + p.getStatus() + ".");
        }
    }

    private static String joinRemarks(String base, String extra) {
        return extra == null || extra.isEmpty() ? base : base + " | " + extra;
    }

    /**
     * Runs the work inside a database transaction (GENERIC METHOD, <T> = result type).
     * commit() if everything worked, rollback() if anything failed.
     */
    private <T> T inTransaction(TransactionWork<T> work) throws SupplyChainException {
        Connection con = null;
        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);
            T result = work.execute(con);
            con.commit();
            return result;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(con);
            throw new DatabaseException("Transaction failed and was cancelled: " + e.getMessage(), e);
        } catch (SupplyChainException e) {
            DBConnection.rollbackQuietly(con);
            throw e;
        } finally {
            DBConnection.closeQuietly(con);
        }
    }
}
