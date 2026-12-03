package blockchain.supplychain.service;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ChainValidator;
import blockchain.supplychain.blockchain.ParallelMiner;
import blockchain.supplychain.blockchain.ValidationReport;
import blockchain.supplychain.dao.BlockDAO;
import blockchain.supplychain.dao.ParticipantDAO;
import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.dao.UserDAO;
import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.ChainTamperedException;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.DatabaseExceptionMapper;
import blockchain.supplychain.exception.ProductNotFoundException;
import blockchain.supplychain.exception.SupplyChainException;
import blockchain.supplychain.exception.UnauthorizedActionException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductCategory;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.util.AppLogger;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BlockchainService {

    private static final AppLogger LOG = AppLogger.getLogger(BlockchainService.class);
    private static final Object CHAIN_LOCK = new Object();
    private static final Set<String> RESERVED_IDS = Collections.synchronizedSet(new HashSet<>());

    private final BlockDAO blockDAO = new BlockDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final ParticipantDAO participantDAO = new ParticipantDAO();
    private final UserDAO userDAO = new UserDAO();

    public Block ensureGenesis() throws SupplyChainException {
        synchronized (CHAIN_LOCK) {
            return inTransaction("ensureGenesis", con -> {
                BlockDAO.ChainTip tip = blockDAO.lockTip(con);
                if (tip.lastIndex >= 0) {
                    return null;
                }
                SupplyChainTransaction genesis = new SupplyChainTransaction(null, TransactionType.GENESIS,
                        null, "SYSTEM", null, "NETWORK", "Origin", "Genesis block of the supply-chain ledger");
                Block block = ParallelMiner.mine(0, System.currentTimeMillis(), Block.GENESIS_PREVIOUS_HASH, genesis);
                blockDAO.insert(con, block);
                blockDAO.updateTip(con, 0, block.getHash());
                LOG.info("blockchain.genesis.mined", "Genesis block created", Map.of("hash", block.getHash()));
                return block;
            });
        }
    }

    public Block registerProduct(Participant manufacturer, String name, ProductCategory category,
                                 String batchNo, String location, String remarks) throws SupplyChainException {
        SupplyChainStateMachine.validateCreate(manufacturer);
        String productId = ProductIdGenerator.next(RESERVED_IDS);
        try {
            synchronized (CHAIN_LOCK) {
                return inTransaction("registerProduct", con -> {
                    productDAO.insert(con, productId, name, category, batchNo, manufacturer.getUserId(),
                            manufacturer.getHeldStatus());
                    SupplyChainTransaction raw = new SupplyChainTransaction(productId, TransactionType.CREATED,
                            manufacturer.getUserId(), manufacturer.getCompany(),
                            manufacturer.getUserId(), manufacturer.getCompany(), location,
                            joinRemarks("Batch " + batchNo + " | " + name, remarks));
                    return appendSignedBlock(con, manufacturer.getUserId(), raw);
                });
            }
        } finally {
            RESERVED_IDS.remove(productId);
        }
    }

    public Block shipProduct(Participant sender, String productId, int receiverId, String location, String remarks)
            throws SupplyChainException {
        synchronized (ProductLockManager.lockFor(productId)) {
            synchronized (CHAIN_LOCK) {
                return inTransaction("shipProduct", con -> {
                    Product p = lockProduct(con, productId);
                    Participant receiver = participantDAO.findById(con, receiverId)
                            .orElseThrow(() -> new UnauthorizedActionException("Receiver not found."));
                    SupplyChainStateMachine.validateShip(sender, p, receiver);
                    productDAO.updateCustody(con, productId, sender.getUserId(), receiver.getUserId(),
                            ProductStatus.IN_TRANSIT);
                    SupplyChainTransaction raw = new SupplyChainTransaction(productId, TransactionType.SHIPPED,
                            sender.getUserId(), sender.getCompany(), receiver.getUserId(), receiver.getCompany(),
                            location, remarks);
                    return appendSignedBlock(con, sender.getUserId(), raw);
                });
            }
        }
    }

    public Block receiveProduct(Participant receiver, String productId, String location, String remarks)
            throws SupplyChainException {
        synchronized (ProductLockManager.lockFor(productId)) {
            synchronized (CHAIN_LOCK) {
                return inTransaction("receiveProduct", con -> {
                    Product p = lockProduct(con, productId);
                    SupplyChainStateMachine.validateReceive(receiver, p);
                    productDAO.updateCustody(con, productId, receiver.getUserId(), null, receiver.getHeldStatus());
                    SupplyChainTransaction raw = new SupplyChainTransaction(productId, TransactionType.RECEIVED,
                            p.getCurrentOwnerId(), p.getCurrentOwnerName(), receiver.getUserId(), receiver.getCompany(),
                            location, remarks);
                    return appendSignedBlock(con, receiver.getUserId(), raw);
                });
            }
        }
    }

    public Block sellProduct(Participant retailer, String productId, String customerName, String location,
                             String remarks) throws SupplyChainException {
        synchronized (ProductLockManager.lockFor(productId)) {
            synchronized (CHAIN_LOCK) {
                return inTransaction("sellProduct", con -> {
                    Product p = lockProduct(con, productId);
                    SupplyChainStateMachine.validateSell(retailer, p);
                    productDAO.updateCustody(con, productId, retailer.getUserId(), null, ProductStatus.SOLD);
                    SupplyChainTransaction raw = new SupplyChainTransaction(productId, TransactionType.SOLD,
                            retailer.getUserId(), retailer.getCompany(), null, "Consumer: " + customerName,
                            location, remarks);
                    return appendSignedBlock(con, retailer.getUserId(), raw);
                });
            }
        }
    }

    public ValidationReport validateChain() throws DatabaseException {
        return ChainValidator.validate(blockDAO.findAll());
    }

    public ProductVerification verifyProduct(String productId) throws SupplyChainException {
        Product product = productDAO.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        List<Block> history = blockDAO.findByProduct(productId);
        return new ProductVerification(product, history, validateChain());
    }

    private Block appendSignedBlock(Connection con, int signerUserId, SupplyChainTransaction rawTx)
            throws SupplyChainException, SQLException {
        BlockDAO.ChainTip tip = blockDAO.lockTip(con);
        if (tip.lastIndex < 0) {
            throw new DatabaseException("The blockchain has no genesis block. Restart the application.");
        }
        ValidationReport report = ChainValidator.validate(blockDAO.findAll(con));
        if (!report.isValid()) {
            LOG.error("blockchain.integrity.failed", "Refused block append due to invalid ledger",
                    Map.of("firstInvalidBlock", report.getFirstInvalidBlock()), null);
            throw new ChainTamperedException(report.getFirstInvalidBlock());
        }
        UserDAO.SigningCredentials creds = userDAO.loadOrCreateSigningCredentials(con, signerUserId);
        SupplyChainTransaction signedTx = rawTx.signedBy(creds.privateKey, creds.publicKeyBase64);
        Block block = ParallelMiner.mine(tip.lastIndex + 1, System.currentTimeMillis(), tip.lastHash, signedTx);
        blockDAO.insert(con, block);
        blockDAO.updateTip(con, block.getIndex(), block.getHash());
        LOG.info("blockchain.block.appended", "Signed block mined and persisted",
                Map.of("blockIndex", block.getIndex(), "txnType", signedTx.getType().name(),
                        "productId", String.valueOf(signedTx.getProductId())));
        return block;
    }

    private Product lockProduct(Connection con, String productId) throws SQLException, ProductNotFoundException {
        return productDAO.lockAndFind(con, productId).orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private static String joinRemarks(String base, String extra) {
        return extra == null || extra.isEmpty() ? base : base + " | " + extra;
    }

    private <T> T inTransaction(String operation, TransactionWork<T> work) throws SupplyChainException {
        Connection con = null;
        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);
            T result = work.execute(con);
            con.commit();
            return result;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(con);
            throw DatabaseExceptionMapper.translate("BlockchainService." + operation, e);
        } catch (SupplyChainException e) {
            DBConnection.rollbackQuietly(con);
            throw e;
        } finally {
            DBConnection.closeQuietly(con);
        }
    }
}
