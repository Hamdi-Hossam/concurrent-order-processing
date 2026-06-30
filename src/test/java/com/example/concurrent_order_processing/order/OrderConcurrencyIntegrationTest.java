package com.example.concurrent_order_processing.order;

import com.example.concurrent_order_processing.common.exception.InsufficientInventoryException;
import com.example.concurrent_order_processing.inventory.entity.Inventory;
import com.example.concurrent_order_processing.inventory.repository.InventoryRepository;
import com.example.concurrent_order_processing.order.dto.request.CreateOrderItemRequest;
import com.example.concurrent_order_processing.order.dto.request.CreateOrderRequest;
import com.example.concurrent_order_processing.order.repository.OrderRepository;
import com.example.concurrent_order_processing.order.service.OrderService;
import com.example.concurrent_order_processing.payment.repository.PaymentRepository;
import com.example.concurrent_order_processing.product.entity.Product;
import com.example.concurrent_order_processing.product.repository.ProductRepository;
import com.example.concurrent_order_processing.user.entity.User;
import com.example.concurrent_order_processing.user.enums.UserRole;
import com.example.concurrent_order_processing.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class OrderConcurrencyIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("concurrent_order_processing_test")
                    .withUsername("postgres")
                    .withPassword("postgres");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    /**
     * We mock KafkaTemplate because this test focuses on DB concurrency.
     * createOrder saves an outbox event, but we don't want Kafka publishing to affect this test.
     */
    @MockitoBean
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void shouldNotOversellInventoryWhenMultipleOrdersAreCreatedConcurrently()
            throws Exception {

        User user = createUser();
        Product product = createProduct();
        createInventory(product, 5);

        int concurrentRequests = 10;

        ExecutorService executorService =
                Executors.newFixedThreadPool(concurrentRequests);

        CountDownLatch readyLatch = new CountDownLatch(concurrentRequests);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successfulOrders = new AtomicInteger();
        AtomicInteger failedOrders = new AtomicInteger();

        List<Callable<Void>> tasks = java.util.stream.IntStream
                .range(0, concurrentRequests)
                .mapToObj(i -> (Callable<Void>) () -> {

                    readyLatch.countDown();
                    startLatch.await();

                    try {
                        CreateOrderRequest request = new CreateOrderRequest(
                                List.of(
                                        new CreateOrderItemRequest(product.getId(), 1)
                                )
                        );

                        orderService.createOrder(user.getId(), request);
                        successfulOrders.incrementAndGet();

                    } catch (InsufficientInventoryException ex) {
                        failedOrders.incrementAndGet();
                    }

                    return null;
                })
                .toList();

        List<Future<Void>> futures = tasks.stream()
                .map(executorService::submit)
                .toList();

        readyLatch.await();
        startLatch.countDown();

        for (Future<Void> future : futures) {
            future.get(10, TimeUnit.SECONDS);
        }

        executorService.shutdown();

        Inventory inventory = inventoryRepository
                .findByProduct_Id(product.getId())
                .orElseThrow();

        assertThat(successfulOrders.get()).isEqualTo(5);
        assertThat(failedOrders.get()).isEqualTo(5);

        assertThat(inventory.getAvailableQuantity()).isEqualTo(0);
        assertThat(inventory.getReservedQuantity()).isEqualTo(5);

        assertThat(orderRepository.count()).isEqualTo(5);
        assertThat(paymentRepository.count()).isEqualTo(5);
    }

    private User createUser() {
        User user = new User();
        user.setName("Test Customer");
        user.setEmail("customer@test.com");
        user.setPassword("password");
        user.setRole(UserRole.CUSTOMER);

        return userRepository.save(user);
    }

    private Product createProduct() {
        Product product = new Product();
        product.setName("Test Laptop");
        product.setDescription("Concurrency test product");
        product.setPrice(BigDecimal.valueOf(1000));
        product.setActive(true);

        return productRepository.save(product);
    }

    private void createInventory(Product product, int availableQuantity) {
        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setAvailableQuantity(availableQuantity);
        inventory.setReservedQuantity(0);

        inventoryRepository.save(inventory);
    }
}