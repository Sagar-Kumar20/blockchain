package blockchain.supplychain.dao;

import blockchain.supplychain.exception.DatabaseException;
import java.util.List;
import java.util.Optional;

/**
 * GENERIC INTERFACE shared by the DAO classes (DAO = Data Access Object).
 *   T = object type (Product, Block, Participant)
 *   K = primary-key type (String, Integer)
 *
 * count() is a DEFAULT method: every DAO gets it automatically.
 * update() is a DEFAULT method that refuses - BlockDAO keeps it, because a
 * block must NEVER be edited through normal application code.
 */
public interface GenericDAO<T, K> {

    Optional<T> findById(K id) throws DatabaseException;

    List<T> findAll() throws DatabaseException;

    default int count() throws DatabaseException {
        return findAll().size();
    }

    default boolean update(T entity) throws DatabaseException {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " does not allow updates.");
    }
}
