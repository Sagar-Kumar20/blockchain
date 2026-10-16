package blockchain.supplychain.dao;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.model.SupplyChainTransaction;
import blockchain.supplychain.model.TransactionType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The blockchain ledger (blocks table) and its tip pointer (chain_state table).
 *
 * update() is NOT overridden: blocks are append-only. The default update()
 * from GenericDAO throws an exception, so normal code can never edit a block.
 */
public class BlockDAO implements GenericDAO<Block, Integer> {

    private static final String SELECT = "SELECT * FROM blocks";
    private static final String INSERT =
            "INSERT INTO blocks (block_index, timestamp_ms, previous_hash, hash, nonce, difficulty, product_id, "
            + "txn_type, from_id, from_party, to_id, to_party, location, remarks) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String LOCK_TIP = "SELECT last_index, last_hash FROM chain_state WHERE id = 1 FOR UPDATE";
    private static final String UPDATE_TIP = "UPDATE chain_state SET last_index = ?, last_hash = ? WHERE id = 1";
    private static final String COUNT = "SELECT COUNT(*) FROM blocks";

    /** The last block's index and hash. */
    public static final class ChainTip {
        public final int lastIndex;
        public final String lastHash;

        ChainTip(int lastIndex, String lastHash) {
            this.lastIndex = lastIndex;
            this.lastHash = lastHash;
        }
    }

    private final DBConnection db = DBConnection.getInstance();

    /**
     * Locks the single chain_state row. While one transaction holds this lock,
     * every other transaction that wants to add a block must WAIT - so two
     * blocks can never get the same index (no "fork" of the chain).
     */
    public ChainTip lockTip(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK_TIP);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("chain_state row is missing. Run the schema script again.");
            }
            return new ChainTip(rs.getInt(1), rs.getString(2));
        }
    }

    public void updateTip(Connection con, int lastIndex, String lastHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_TIP)) {
            ps.setInt(1, lastIndex);
            ps.setString(2, lastHash);
            ps.executeUpdate();
        }
    }

    public void insert(Connection con, Block b) throws SQLException {
        SupplyChainTransaction t = b.getTransaction();
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setInt(1, b.getIndex());
            ps.setLong(2, b.getTimestampMs());
            ps.setString(3, b.getPreviousHash());
            ps.setString(4, b.getHash());
            ps.setLong(5, b.getNonce());
            ps.setInt(6, b.getDifficulty());
            ps.setString(7, t.getProductId());
            ps.setString(8, t.getType().name());
            setNullableInt(ps, 9, t.getFromId());
            ps.setString(10, t.getFromParty());
            setNullableInt(ps, 11, t.getToId());
            ps.setString(12, t.getToParty());
            ps.setString(13, t.getLocation());
            ps.setString(14, t.getRemarks());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Block> findById(Integer index) throws DatabaseException {
        try (Connection con = db.getConnection()) {
            return findById(con, index);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load block: " + e.getMessage(), e);
        }
    }

    public Optional<Block> findById(Connection con, int index) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE block_index = ?")) {
            ps.setInt(1, index);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Block> findAll() throws DatabaseException {
        try (Connection con = db.getConnection()) {
            return findAll(con);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load the blockchain: " + e.getMessage(), e);
        }
    }

    /** The whole chain in order, read inside the caller's transaction. */
    public List<Block> findAll(Connection con) throws SQLException {
        List<Block> chain = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY block_index");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                chain.add(mapRow(rs));
            }
        }
        return chain;
    }

    /** Every block that mentions this product = its complete history. */
    public List<Block> findByProduct(String productId) throws DatabaseException {
        List<Block> list = new ArrayList<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE product_id = ? ORDER BY block_index")) {
            ps.setString(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load product history: " + e.getMessage(), e);
        }
        return list;
    }

    /** Faster than the default count(): the database counts, no rows are loaded. */
    @Override
    public int count() throws DatabaseException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(COUNT);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DatabaseException("Could not count blocks: " + e.getMessage(), e);
        }
    }

    private Block mapRow(ResultSet rs) throws SQLException {
        SupplyChainTransaction tx = new SupplyChainTransaction(
                rs.getString("product_id"),
                TransactionType.valueOf(rs.getString("txn_type")),
                getNullableInt(rs, "from_id"),
                rs.getString("from_party"),
                getNullableInt(rs, "to_id"),
                rs.getString("to_party"),
                rs.getString("location"),
                rs.getString("remarks"));
        return new Block(rs.getInt("block_index"), rs.getLong("timestamp_ms"), rs.getString("previous_hash"),
                rs.getInt("difficulty"), tx, rs.getLong("nonce"), rs.getString("hash"));
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int v = rs.getInt(column);
        return rs.wasNull() ? null : v;
    }
}
