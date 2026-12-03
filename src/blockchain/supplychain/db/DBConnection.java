package blockchain.supplychain.db;

import blockchain.supplychain.config.AppConfig;
import blockchain.supplychain.exception.DatabaseErrorCode;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.DatabaseExceptionMapper;
import blockchain.supplychain.util.AppLogger;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;

public final class DBConnection {

    private static final AppLogger LOG = AppLogger.getLogger(DBConnection.class);
    private static volatile DBConnection instance;

    private final String url;
    private final String user;
    private final String password;

    private DBConnection() {
        this.url = AppConfig.getDbUrl();
        this.user = AppConfig.getDbUser();
        this.password = AppConfig.getDbPassword();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOG.error("db.driver.missing", "MySQL Connector/J driver not found on classpath",
                    Map.of("driver", "com.mysql.cj.jdbc.Driver"), e);
        }
    }

    public static DBConnection getInstance() {
        if (instance == null) {
            synchronized (DBConnection.class) {
                if (instance == null) {
                    instance = new DBConnection();
                }
            }
        }
        return instance;
    }

    public Connection getConnection() throws DatabaseException {
        if (user == null || user.isBlank() || password == null || password.isBlank()) {
            LOG.error("db.config.missing", "Database credentials are not configured",
                    Map.of("url", url, "expectedEnv", "CHAINTRACK_DB_USER, CHAINTRACK_DB_PASSWORD"), null);
            throw new DatabaseException(
                    DatabaseErrorCode.CONFIGURATION_ERROR,
                    "DBConnection.getConnection",
                    null,
                    0,
                    "Database credentials are missing. Set CHAINTRACK_DB_USER and CHAINTRACK_DB_PASSWORD "
                            + "environment variables or configure config/db.properties.",
                    null
            );
        }
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("DBConnection.getConnection", e);
        }
    }

    public static void rollbackQuietly(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException e) {
                LOG.warn("db.rollback.failed", "Rollback failed during cleanup",
                        Map.of("sqlState", String.valueOf(e.getSQLState())));
            }
        }
    }

    public static void closeQuietly(Connection con) {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException e) {
                LOG.warn("db.close.failed", "Connection close failed during cleanup",
                        Map.of("sqlState", String.valueOf(e.getSQLState())));
            }
        }
    }
}
