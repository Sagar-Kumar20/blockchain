package blockchain.supplychain.service;

import blockchain.supplychain.exception.SupplyChainException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * GENERIC FUNCTIONAL INTERFACE: "some database work that returns a T".
 * Like Callable<T>, but it receives the Connection and may throw our checked
 * exceptions. Lambdas of this type are passed to BlockchainService.inTransaction().
 */
@FunctionalInterface
public interface TransactionWork<T> {

    T execute(Connection con) throws SupplyChainException, SQLException;
}
