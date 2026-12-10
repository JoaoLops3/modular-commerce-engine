package org.example.projeto.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.example.projeto.TestcontainersConfiguration;
import org.example.projeto.inventory.api.OrderResponse;
import org.example.projeto.inventory.api.ProductResponse;
import org.example.projeto.inventory.infrastructure.OrderRepository;
import org.example.projeto.inventory.infrastructure.ProductRepository;
import org.example.projeto.shared.web.ApiError;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InventoryApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    private RestClient client;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void createAndListProducts() {
        ResponseEntity<ProductResponse> created = client.post()
                .uri("/api/inventory/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("sku", "SKU-1", "name", "Camiseta", "stockQuantity", 10))
                .retrieve()
                .toEntity(ProductResponse.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull();
        assertThat(created.getBody().sku()).isEqualTo("SKU-1");
        assertThat(created.getBody().stockQuantity()).isEqualTo(10);

        List<ProductResponse> listed = client.get()
                .uri("/api/inventory/products")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });

        assertThat(listed).hasSize(1);
        assertThat(listed.getFirst().sku()).isEqualTo("SKU-1");
    }

    @Test
    void placeOrderDebitsStockAtomically() {
        long productId = createProduct("SKU-OK", "Produto OK", 5);
        var updatedAtBefore = productRepository.findById(productId).orElseThrow().getUpdatedAt();

        ResponseEntity<OrderResponse> response = client.post()
                .uri("/api/inventory/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", List.of(Map.of("productId", productId, "quantity", 2))))
                .retrieve()
                .toEntity(OrderResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status().name()).isEqualTo("CONFIRMED");
        assertThat(productRepository.findById(productId).orElseThrow().getStockQuantity()).isEqualTo(3);
        assertThat(productRepository.findById(productId).orElseThrow().getUpdatedAt()).isAfter(updatedAtBefore);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void insufficientStockReturns409() {
        long productId = createProduct("SKU-LOW", "Estoque baixo", 1);

        ResponseEntity<ApiError> response = client.post()
                .uri("/api/inventory/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", List.of(Map.of("productId", productId, "quantity", 2))))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).contains("Estoque insuficiente");
        assertThat(productRepository.findById(productId).orElseThrow().getStockQuantity()).isEqualTo(1);
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void unknownProductReturns404() {
        ResponseEntity<ApiError> response = client.post()
                .uri("/api/inventory/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", List.of(Map.of("productId", 999999L, "quantity", 1))))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
    }

    @Test
    void invalidPayloadReturns400() {
        ResponseEntity<ApiError> emptyItems = client.post()
                .uri("/api/inventory/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", List.of()))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));
        assertThat(emptyItems.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<ApiError> zeroQty = client.post()
                .uri("/api/inventory/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", List.of(Map.of("productId", 1L, "quantity", 0))))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));
        assertThat(zeroQty.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<ApiError> blankSku = client.post()
                .uri("/api/inventory/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("sku", "", "name", "X", "stockQuantity", 1))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));
        assertThat(blankSku.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void multiItemFailureRollsBackAllDebits() {
        long firstId = createProduct("SKU-A", "Item A", 5);
        long secondId = createProduct("SKU-B", "Item B", 0);

        ResponseEntity<ApiError> response = client.post()
                .uri("/api/inventory/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", List.of(
                        Map.of("productId", firstId, "quantity", 1),
                        Map.of("productId", secondId, "quantity", 1)
                )))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(productRepository.findById(firstId).orElseThrow().getStockQuantity()).isEqualTo(5);
        assertThat(productRepository.findById(secondId).orElseThrow().getStockQuantity()).isEqualTo(0);
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void lastUnitConcurrentPurchaseAllowsOnlyOneSuccess() throws Exception {
        long productId = createProduct("SKU-LAST", "Última unidade", 1);
        Map<String, Object> body = Map.of(
                "items", List.of(Map.of("productId", productId, "quantity", 1))
        );

        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger created = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        try {
            Future<?> first = executor.submit(() -> placeOrderConcurrently(body, ready, start, created, conflicts));
            Future<?> second = executor.submit(() -> placeOrderConcurrently(body, ready, start, created, conflicts));

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            first.get(15, TimeUnit.SECONDS);
            second.get(15, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        assertThat(created.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(1);
        assertThat(productRepository.findById(productId).orElseThrow().getStockQuantity()).isEqualTo(0);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void concurrentOppositeItemOrderDoesNotDeadlockAndDebitsConsistently() throws Exception {
        long productA = createProduct("SKU-ORD-A", "Produto A", 1);
        long productB = createProduct("SKU-ORD-B", "Produto B", 1);

        // Payloads em ordens opostas: sem ordenação por productId, A→B vs B→A pode deadlock.
        Map<String, Object> orderAThenB = Map.of(
                "items", List.of(
                        Map.of("productId", productA, "quantity", 1),
                        Map.of("productId", productB, "quantity", 1)
                )
        );
        Map<String, Object> orderBThenA = Map.of(
                "items", List.of(
                        Map.of("productId", productB, "quantity", 1),
                        Map.of("productId", productA, "quantity", 1)
                )
        );

        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger created = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();

        try {
            Future<?> first = executor.submit(
                    () -> placeOrderConcurrently(orderAThenB, ready, start, created, conflicts));
            Future<?> second = executor.submit(
                    () -> placeOrderConcurrently(orderBThenA, ready, start, created, conflicts));

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            first.get(15, TimeUnit.SECONDS);
            second.get(15, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        assertThat(created.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(1);
        assertThat(productRepository.findById(productA).orElseThrow().getStockQuantity()).isEqualTo(0);
        assertThat(productRepository.findById(productB).orElseThrow().getStockQuantity()).isEqualTo(0);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    private void placeOrderConcurrently(
            Map<String, Object> body,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger created,
            AtomicInteger conflicts
    ) {
        try {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            ResponseEntity<Void> response = client.post()
                    .uri("/api/inventory/orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((req, res) -> ResponseEntity.status(res.getStatusCode()).build());

            if (response.getStatusCode().value() == 201) {
                created.incrementAndGet();
            } else if (response.getStatusCode().value() == 409) {
                conflicts.incrementAndGet();
            } else {
                throw new IllegalStateException("Status inesperado: " + response.getStatusCode());
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private long createProduct(String sku, String name, int stock) {
        ResponseEntity<ProductResponse> created = client.post()
                .uri("/api/inventory/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("sku", sku, "name", name, "stockQuantity", stock))
                .retrieve()
                .toEntity(ProductResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull();
        return created.getBody().id();
    }
}
