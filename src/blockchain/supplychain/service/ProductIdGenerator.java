package blockchain.supplychain.service;

import blockchain.supplychain.dao.ProductDAO;
import blockchain.supplychain.exception.DatabaseException;
import java.security.SecureRandom;
import java.time.Year;
import java.util.Set;

/**
 * Creates unique product IDs like PRD-26-04817.
 * "static synchronized" locks on the class itself, so two manufacturers
 * registering at the same moment can never receive the same ID.
 * Generated IDs are also remembered in a Set until they are saved.
 */
public final class ProductIdGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private ProductIdGenerator() {
    }

    public static synchronized String next(Set<String> reservedInThisRun) throws DatabaseException {
        Set<String> used = new ProductDAO().getAllProductIds();
        String yy = String.format("%02d", Year.now().getValue() % 100);
        String id;
        do {
            id = "PRD-" + yy + "-" + String.format("%05d", RANDOM.nextInt(100_000));
        } while (used.contains(id) || reservedInThisRun.contains(id));
        reservedInThisRun.add(id);
        return id;
    }
}
