package blockchain.supplychain.exception;

import blockchain.supplychain.util.AppLogger;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DatabaseExceptionMapper {

    private static final AppLogger LOG = AppLogger.getLogger(DatabaseExceptionMapper.class);

    private DatabaseExceptionMapper() {
    }

    public static DatabaseException translate(String operation, SQLException e) {
        String sqlState = e.getSQLState();
        int vendorCode = e.getErrorCode();
        DatabaseErrorCode code = classify(sqlState, vendorCode);
        String userMessage = friendlyMessage(code, operation);

        Map<String, Object> ctx = new LinkedHashMap<>();
        ctx.put("operation", operation);
        ctx.put("errorCode", code.name());
        ctx.put("sqlState", sqlState == null ? "NONE" : sqlState);
        ctx.put("vendorCode", vendorCode);
        LOG.error("db.operation.failed", userMessage, ctx, e);

        return new DatabaseException(code, operation, sqlState, vendorCode, userMessage, e);
    }

    private static DatabaseErrorCode classify(String sqlState, int vendorCode) {
        if (vendorCode == 1062) return DatabaseErrorCode.DUPLICATE_ENTRY;
        if (vendorCode == 1451 || vendorCode == 1452) return DatabaseErrorCode.CONSTRAINT_VIOLATION;
        if (vendorCode == 1213 || vendorCode == 1205) return DatabaseErrorCode.DEADLOCK_OR_LOCK_TIMEOUT;
        if (vendorCode == 1146 || vendorCode == 1054) return DatabaseErrorCode.SCHEMA_MISMATCH;
        if (sqlState != null && sqlState.startsWith("08")) return DatabaseErrorCode.CONNECTION_FAILED;
        if (sqlState != null && sqlState.startsWith("23")) return DatabaseErrorCode.CONSTRAINT_VIOLATION;
        if (sqlState != null && sqlState.startsWith("40")) return DatabaseErrorCode.DEADLOCK_OR_LOCK_TIMEOUT;
        return DatabaseErrorCode.QUERY_FAILED;
    }

    private static String friendlyMessage(DatabaseErrorCode code, String operation) {
        switch (code) {
            case CONNECTION_FAILED:
                return "Could not connect to the database. Verify MySQL is running and credentials are configured.";
            case DUPLICATE_ENTRY:
                return "A record with the same unique value already exists (" + operation + ").";
            case CONSTRAINT_VIOLATION:
                return "Database integrity constraint prevented the operation (" + operation + ").";
            case DEADLOCK_OR_LOCK_TIMEOUT:
                return "The database was busy processing another transaction. Please retry (" + operation + ").";
            case SCHEMA_MISMATCH:
                return "Database schema is out of date. Run sql/01_schema.sql.";
            default:
                return "Database operation failed (" + operation + "). Check logs for details.";
        }
    }
}
