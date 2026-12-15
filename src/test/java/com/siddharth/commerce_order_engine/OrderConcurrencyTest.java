package com.siddharth.commerce_order_engine;

import com.siddharth.commerce_order_engine.dto.CreateOrderRequest;
import com.siddharth.commerce_order_engine.dto.OrderItemRequest;
import com.siddharth.commerce_order_engine.exception.InsufficientStockException;
import com.siddharth.commerce_order_engine.model.Product;
import com.siddharth.commerce_order_engine.repository.OrderRepository;
import com.siddharth.commerce_order_engine.repository.ProductRepository;
import com.siddharth.commerce_order_engine.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("postgres")
public class OrderConcurrencyTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    private Long productId;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();

        Product limitedEdition = Product.builder()
                .name("Limited Mechanical Keyboard")
                .description("Only 10 units in stock")
                .category("Electronics")
                .price(new BigDecimal("149.99"))
                .stockQuantity(10)
                .build();
        productId = productRepository.save(limitedEdition).getId();
    }

    @Test
    void test50ConcurrentOrdersFor10Items() throws InterruptedException {
        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startGun = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger outOfStockCount = new AtomicInteger(0);
        AtomicInteger lockConflictCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final String buyerEmail = "buyer" + i + "@example.com";
            executor.submit(() -> {
                try {
                    readyLatch.countDown();
                    startGun.await();
                    CreateOrderRequest req = new CreateOrderRequest(
                            List.of(new OrderItemRequest(productId, 1))
                    );
                    orderService.placeOrder(req, buyerEmail);
                    successCount.incrementAndGet();
                } catch (InsufficientStockException e) {
                    outOfStockCount.incrementAndGet();
                } catch (ConcurrencyFailureException e) {
                    lockConflictCount.incrementAndGet();
                } catch (Exception e) {
                    System.out.println("Unexpected error: " + e.getMessage());
                } finally {
                    doneLatch.countDown();
                }
            });
        }
        readyLatch.await();
        startGun.countDown();
        doneLatch.await();
        executor.shutdown();

        Product updated = productRepository.findById(productId).orElseThrow();
        System.out.println("=== 50-THREAD CONCURRENCY RESULTS ===");
        System.out.println("Succeeded orders : " + successCount.get());
        System.out.println("Out-of-stock (409) : " + outOfStockCount.get());
        System.out.println("Lock conflicts : " + lockConflictCount.get());
        System.out.println("Final DB stock : " + updated.getStockQuantity());

        assertEquals(0, updated.getStockQuantity(), "Stock must never go negative");
        assertEquals(10, successCount.get(), "Exactly 10 orders should succeed");
    }
}
