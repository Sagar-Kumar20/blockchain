package blockchain.supplychain.dao;

import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.model.DashboardStats;
import blockchain.supplychain.model.ProductStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.Map;

/** COUNT / GROUP BY queries for the admin dashboard. */
public class ReportDAO {

    private static final String COUNTS =
            "SELECT (SELECT COUNT(*) FROM users WHERE role <> 'ADMIN') AS participants, "
            + "(SELECT COUNT(*) FROM users WHERE role <> 'ADMIN' AND status = 'PENDING') AS pending, "
            + "(SELECT COUNT(*) FROM products) AS products, "
            + "(SELECT COUNT(*) FROM blocks) AS blocks";
    private static final String BY_STATUS = "SELECT status, COUNT(*) FROM products GROUP BY status";

    private final DBConnection db = DBConnection.getInstance();

    public DashboardStats getStats() throws DatabaseException {
        try (Connection con = db.getConnection()) {
            // EnumMap: a Map whose keys are enum constants - keeps enum order, very fast
            Map<ProductStatus, Integer> byStatus = new EnumMap<>(ProductStatus.class);
            for (ProductStatus s : ProductStatus.values()) {
                byStatus.put(s, 0);
            }
            try (PreparedStatement ps = con.prepareStatement(BY_STATUS);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    byStatus.put(ProductStatus.valueOf(rs.getString(1)), rs.getInt(2));
                }
            }
            try (PreparedStatement ps = con.prepareStatement(COUNTS);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new DashboardStats(rs.getInt("participants"), rs.getInt("pending"),
                        rs.getInt("products"), rs.getInt("blocks"), byStatus);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load dashboard: " + e.getMessage(), e);
        }
    }
}
