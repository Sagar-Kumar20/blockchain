package blockchain.supplychain.exception;

public class DatabaseException extends SupplyChainException {

    private final DatabaseErrorCode errorCode;
    private final String operation;
    private final String sqlState;
    private final int vendorErrorCode;

    public DatabaseException(String message) {
        this(DatabaseErrorCode.QUERY_FAILED, "unknown", null, 0, message, null);
    }

    public DatabaseException(String message, Throwable cause) {
        this(DatabaseErrorCode.QUERY_FAILED, "unknown", null, 0, message, cause);
    }

    public DatabaseException(DatabaseErrorCode errorCode, String operation, String sqlState,
                             int vendorErrorCode, String userMessage, Throwable cause) {
        super(userMessage, cause);
        this.errorCode = errorCode;
        this.operation = operation;
        this.sqlState = sqlState;
        this.vendorErrorCode = vendorErrorCode;
    }

    public DatabaseErrorCode getErrorCode() { return errorCode; }
    public String getOperation()            { return operation; }
    public String getSqlState()             { return sqlState; }
    public int getVendorErrorCode()         { return vendorErrorCode; }
}
