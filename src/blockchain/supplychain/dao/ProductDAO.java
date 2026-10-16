package blockchain.supplychain.dao;

import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductCategory;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.Role;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Current state of products (products table).
 * Uses a 3-way JOIN with users to get manufacturer, owner and receiver names.
 */
public class ProductDAO implements GenericDAO<Product, String> {

    private static final String SELECT =
            "SELECT p.*, m.company AS m_company, o.company AS o_company, o.role AS o_role, r.company AS r_company "
            + "FROM products p "
            + "JOIN users m ON m.user_id = p.manufacturer_id "
            + "JOIN users o ON o.user_id = p.current_owner_id "
            + "LEFT JOIN users r ON r.user_id = p.pending_receiver_id";
    private static final String INSERT =
            "INSERT INTO products (product_id, name, category, batch_no, manufacturer_id, current_owner_id, status) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_CUSTODY =
            "UPDATE products SET current_owner_id = ?, pending_receiver_id = ?, status = ? WHERE product_id = ?";
    private static final String LOCK = "SELECT product_id FROM products WHERE product_id = ? FOR UPDATE";
    private static final String ALL_IDS = "SELECT product_id FROM products";

    private final DBConnection db = DBConnection.getInstance();

    public void insert(Connection con, String productId, String name, ProductCategory category, String batchNo,
                       int manufacturerId, ProductStatus status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setString(1, productId);
            ps.setString(2, name);
            ps.setString(3, category.name());
            ps.setString(4, batchNo);
            ps.setInt(5, manufacturerId);
            ps.setInt(6, manufacturerId);
            ps.setString(7, status.name());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Product> findById(String productId) throws DatabaseException {
        List<Product> list = query(SELECT + " WHERE p.product_id = ?", productId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Product> findAll() throws DatabaseException {
        return query(SELECT + " ORDER BY p.created_at DESC", null);
    }

    /** Products currently held by this participant. */
    public List<Product> findByOwner(int ownerId) throws DatabaseException {
        return query(SELECT + " WHERE p.current_owner_id = ? ORDER BY p.created_at DESC", ownerId);
    }

    /** Products shipped TO this participant and not yet received. */
    public List<Product> findIncoming(int receiverId) throws DatabaseException {
        return query(SELECT + " WHERE p.pending_receiver_id = ? AND p.status = 'IN_TRANSIT' ORDER BY p.product_id",
                receiverId);
    }

    /**
     * Locks the product row until the transaction ends (SELECT ... FOR UPDATE)
     * and then reads its latest state.
     */
    public Optional<Product> lockAndFind(Connection con, String productId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK)) {
            ps.setString(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE p.product_id = ?")) {
            ps.setString(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public void updateCustody(Connection con, String productId, int ownerId, Integer pendingReceiverId,
                              ProductStatus status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_CUSTODY)) {
            ps.setInt(1, ownerId);
            if (pendingReceiverId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, pendingReceiverId);
            }
            ps.setString(3, status.name());
            ps.setString(4, productId);
            ps.executeUpdate();
        }
    }

    /** Every product ID as a HashSet - very fast contains() when creating new IDs. */
    public Set<String> getAllProductIds() throws DatabaseException {
        Set<String> ids = new HashSet<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(ALL_IDS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString(1));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load product IDs: " + e.getMessage(), e);
        }
        return ids;
    }

    private List<Product> query(String sql, Object param) throws DatabaseException {
        List<Product> list = new ArrayList<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (param != null) {
                ps.setObject(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load products: " + e.getMessage(), e);
        }
        return list;
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        int receiver = rs.getInt("pending_receiver_id");
        Integer receiverId = rs.wasNull() ? null : receiver;
        Timestamp created = rs.getTimestamp("created_at");
        return new Product(
                rs.getString("product_id"),
                rs.getString("name"),
                ProductCategory.valueOf(rs.getString("category")),
                rs.getString("batch_no"),
                rs.getInt("manufacturer_id"),
                rs.getString("m_company"),
                rs.getInt("current_owner_id"),
                rs.getString("o_company"),
                Role.valueOf(rs.getString("o_role")),
                receiverId,
                rs.getString("r_company"),
                ProductStatus.valueOf(rs.getString("status")),
                created == null ? null : created.toLocalDateTime());
    }
}
