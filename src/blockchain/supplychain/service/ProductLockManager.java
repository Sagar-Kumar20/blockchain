package blockchain.supplychain.service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * ONE lock object per product ID.
 * Two people changing the SAME product must wait for each other, but work on
 * different products should not block. ConcurrentHashMap is a thread-safe Map,
 * and computeIfAbsent() guarantees exactly one lock object per product.
 */
public final class ProductLockManager {

    private static final ConcurrentMap<String, Object> LOCKS = new ConcurrentHashMap<>();

    private ProductLockManager() {
    }

    public static Object lockFor(String productId) {
        return LOCKS.computeIfAbsent(productId, id -> new Object());
    }
}
