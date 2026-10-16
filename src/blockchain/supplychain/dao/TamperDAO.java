package blockchain.supplychain.dao;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.InvalidInputException;
import blockchain.supplychain.model.TamperField;
import blockchain.supplychain.model.TamperRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DEMO ONLY - simulates an attacker who edits the database directly,
 * bypassing the blockchain. Every change is logged in tamper_log so the
 * admin can restore the original data afterwards.
 */
public class TamperDAO {

    private static final String LOG_INSERT =
            "INSERT INTO tamper_log (block_index, field_name, original_value, new_value, original_hash, hash_recalculated) "
            + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String LOG_ALL = "SELECT * FROM tamper_log ORDER BY id DESC";
    private static final String LOG_ACTIVE_FOR_BLOCK =
            "SELECT * FROM tamper_log WHERE block_index = ? AND restored = 0 AND id >= ? ORDER BY id DESC FOR UPDATE";
    private static final String LOG_ACTIVE_ALL = "SELECT * FROM tamper_log WHERE restored = 0 ORDER BY id DESC FOR UPDATE";
    private static final String LOG_MARK = "UPDATE tamper_log SET restored = 1 WHERE id = ?";
    private static final String LOG_FIND = "SELECT block_index FROM tamper_log WHERE id = ?";

    private final DBConnection db = DBConnection.getInstance();
    private final BlockDAO blockDAO = new BlockDAO();

    /**
     * @param recalculateHash true = "smarter attacker" who also rewrites the hash
     *                        of the changed block (then the NEXT block's link breaks)
     */
    public void tamper(int blockIndex, TamperField field, String newValue, boolean recalculateHash)
            throws DatabaseException, InvalidInputException {
        if (blockIndex == 0) {
            throw new InvalidInputException("The genesis block (#0) has no product data. Choose block #1 or later.");
        }
        Connection con = null;
        try {
            con = db.getConnection();
            con.setAutoCommit(false);
            String original;
            String originalHash;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT " + field.getColumn() + ", hash FROM blocks WHERE block_index = ? FOR UPDATE")) {
                ps.setInt(1, blockIndex);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new InvalidInputException("Block #" + blockIndex + " does not exist.");
                    }
                    original = rs.getString(1);
                    originalHash = rs.getString(2);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE blocks SET " + field.getColumn() + " = ? WHERE block_index = ?")) {
                ps.setString(1, newValue);
                ps.setInt(2, blockIndex);
                ps.executeUpdate();
            }
            if (recalculateHash) {
                Block changed = blockDAO.findById(con, blockIndex).orElseThrow();
                try (PreparedStatement ps = con.prepareStatement("UPDATE blocks SET hash = ? WHERE block_index = ?")) {
                    ps.setString(1, changed.calculateHash());
                    ps.setInt(2, blockIndex);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = con.prepareStatement(LOG_INSERT)) {
                ps.setInt(1, blockIndex);
                ps.setString(2, field.name());
                ps.setString(3, original);
                ps.setString(4, newValue);
                ps.setString(5, originalHash);
                ps.setBoolean(6, recalculateHash);
                ps.executeUpdate();
            }
            con.commit();
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(con);
            throw new DatabaseException("Tamper simulation failed: " + e.getMessage(), e);
        } catch (InvalidInputException e) {
            DBConnection.rollbackQuietly(con);
            throw e;
        } finally {
            DBConnection.closeQuietly(con);
        }
    }

    public List<TamperRecord> findAll() throws DatabaseException {
        List<TamperRecord> list = new ArrayList<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(LOG_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load tamper log: " + e.getMessage(), e);
        }
        return list;
    }

    /**
     * Restores one tamper record. Newer edits on the same block are undone first
     * (newest first), so the original data and hash come back exactly.
     * @return number of changes undone
     */
    public int restore(int logId) throws DatabaseException {
        Connection con = null;
        try {
            con = db.getConnection();
            con.setAutoCommit(false);
            int blockIndex;
            try (PreparedStatement ps = con.prepareStatement(LOG_FIND)) {
                ps.setInt(1, logId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return 0;
                    }
                    blockIndex = rs.getInt(1);
                }
            }
            int undone;
            try (PreparedStatement ps = con.prepareStatement(LOG_ACTIVE_FOR_BLOCK)) {
                ps.setInt(1, blockIndex);
                ps.setInt(2, logId);
                undone = undo(con, ps);
            }
            con.commit();
            return undone;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(con);
            throw new DatabaseException("Restore failed: " + e.getMessage(), e);
        } finally {
            DBConnection.closeQuietly(con);
        }
    }

    /** Undoes every active tamper, newest first. */
    public int restoreAll() throws DatabaseException {
        Connection con = null;
        try {
            con = db.getConnection();
            con.setAutoCommit(false);
            int undone;
            try (PreparedStatement ps = con.prepareStatement(LOG_ACTIVE_ALL)) {
                undone = undo(con, ps);
            }
            con.commit();
            return undone;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(con);
            throw new DatabaseException("Restore failed: " + e.getMessage(), e);
        } finally {
            DBConnection.closeQuietly(con);
        }
    }

    private int undo(Connection con, PreparedStatement select) throws SQLException {
        List<TamperRecord> records = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        try (ResultSet rs = select.executeQuery()) {
            while (rs.next()) {
                records.add(mapRow(rs));
                hashes.add(rs.getString("original_hash"));
            }
        }
        for (int i = 0; i < records.size(); i++) {
            TamperRecord r = records.get(i);
            TamperField field = TamperField.valueOf(r.getField());
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE blocks SET " + field.getColumn() + " = ?, hash = ? WHERE block_index = ?")) {
                ps.setString(1, r.getOriginalValue());
                ps.setString(2, hashes.get(i));
                ps.setInt(3, r.getBlockIndex());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(LOG_MARK)) {
                ps.setInt(1, r.getId());
                ps.executeUpdate();
            }
        }
        return records.size();
    }

    private TamperRecord mapRow(ResultSet rs) throws SQLException {
        Timestamp t = rs.getTimestamp("tampered_at");
        return new TamperRecord(rs.getInt("id"), rs.getInt("block_index"), rs.getString("field_name"),
                rs.getString("original_value"), rs.getString("new_value"), rs.getBoolean("hash_recalculated"),
                t == null ? null : t.toLocalDateTime(), rs.getBoolean("restored"));
    }
}
