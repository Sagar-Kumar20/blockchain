package blockchain.supplychain.service;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.blockchain.ChainValidator;
import blockchain.supplychain.blockchain.ParallelMiner;
import blockchain.supplychain.exception.InvalidStateTransitionException;
import blockchain.supplychain.model.*;
import blockchain.supplychain.participant.*;
import blockchain.supplychain.util.SignatureUtil;
import java.security.KeyPair;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConcurrentTransactionTest {

    @Test
    void concurrentShipmentsOnSameProductAllowExactlyOneSuccess() throws Exception {
        Participant mfg = new Manufacturer(1, "mfg1", "Alice", "Acme", "Pune", "a@a.com", "9876543210", ParticipantStatus.ACTIVE);
        Participant dist = new Distributor(2, "dist1", "Bob", "DistCo", "Mumbai", "b@b.com", "9876543211", ParticipantStatus.ACTIVE);
        String productId = "PRD-26-99999";

        AtomicReference<Product> sharedProduct = new AtomicReference<>(new Product(
                productId, "Chip", ProductCategory.ELECTRONICS, "B-9",
                1, "Acme", 1, "Acme", Role.MANUFACTURER, null, null, ProductStatus.AT_MANUFACTURER, LocalDateTime.now()));

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger invalidTransitions = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                synchronized (ProductLockManager.lockFor(productId)) {
                    try {
                        Product current = sharedProduct.get();
                        SupplyChainStateMachine.validateShip(mfg, current, dist);
                        sharedProduct.set(new Product(productId, "Chip", ProductCategory.ELECTRONICS, "B-9",
                                1, "Acme", 1, "Acme", Role.MANUFACTURER, 2, "DistCo", ProductStatus.IN_TRANSIT, current.getCreatedAt()));
                        successes.incrementAndGet();
                    } catch (InvalidStateTransitionException expected) {
                        invalidTransitions.incrementAndGet();
                    }
                }
                return null;
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(1, successes.get());
        assertEquals(threads - 1, invalidTransitions.get());
    }

    @Test
    void concurrentBlockAppendsRemainLinearAndValid() throws Exception {
        KeyPair kp = SignatureUtil.generateKeyPair();
        String pub = SignatureUtil.encodePublicKey(kp.getPublic());
        Object chainLock = new Object();
        List<Block> chain = new ArrayList<>();
        chain.add(ParallelMiner.mine(0, System.currentTimeMillis(), Block.GENESIS_PREVIOUS_HASH,
                new SupplyChainTransaction(null, TransactionType.GENESIS, null, "SYS", null, "NET", "Origin", "Init"), 2));

        int workers = 6;
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < workers; i++) {
            final int id = i + 1;
            futures.add(pool.submit(() -> {
                start.await();
                synchronized (chainLock) {
                    Block tip = chain.get(chain.size() - 1);
                    SupplyChainTransaction tx = new SupplyChainTransaction(
                            String.format("PRD-26-%05d", id), TransactionType.CREATED, 1, "Acme", 1, "Acme", "Pune", "Batch " + id)
                            .signedBy(kp.getPrivate(), pub);
                    Block next = ParallelMiner.mine(tip.getIndex() + 1, System.currentTimeMillis(), tip.getHash(), tx, 2);
                    chain.add(next);
                }
                return null;
            }));
        }

        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(workers + 1, chain.size());
        assertTrue(ChainValidator.validate(chain).isValid());
    }
}
