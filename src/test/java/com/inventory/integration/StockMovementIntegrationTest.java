package com.inventory.integration;

import com.inventory.common.crypto.Sha256Hasher;
import com.inventory.common.exception.UnprocessableContentException;
import com.inventory.security.identity.CurrentUserProvider;
import com.inventory.stockmovement.dto.request.CorrectionRequest;
import com.inventory.stockmovement.dto.request.StockMovementRequest;
import com.inventory.stockmovement.dto.response.StockMovementResponse;
import com.inventory.stockmovement.entity.StockMovement;
import com.inventory.stockmovement.enums.StockMovementType;
import com.inventory.stockmovement.mapper.StockMovementMapper;
import com.inventory.stockmovement.service.StockMovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest
public class StockMovementIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    private StockMovementMapper stockMovementMapper;

    @MockitoBean
    private CurrentUserProvider currentUserProvider;

    @Autowired
    private StockMovementService stockMovementService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Sha256Hasher sha256Hasher;

    private long dataPreparation() {
        UUID randomUuid = UUID.randomUUID();
        String categoryName = "Furniture" + randomUuid;
        String sku = "SKU-";
        String skuRandomPart = randomUuid.toString();
        skuRandomPart = skuRandomPart.replace("-", "");
        skuRandomPart = skuRandomPart.toUpperCase(Locale.ROOT);
        skuRandomPart = skuRandomPart.substring(0, 26);
        sku = sku + skuRandomPart;
        String productName = "Chair" + randomUuid;
        BigDecimal price = BigDecimal.valueOf(100);
        long quantity = 10L;
        long categoryId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.categories (name) VALUES (?) RETURNING id",
                Long.class,
                categoryName
        ));
        long productId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.products (sku, name, price, category_id) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class,
                sku, productName, price, categoryId
        ));
        jdbcTemplate.update(
                "INSERT INTO inventory.inventory (product_id, quantity) VALUES (?, ?)",
                productId, quantity
        );
        return productId;
    }

    @Test
    public void createStockMovementRollback() {
        long productId = dataPreparation();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(productId, StockMovementType.STOCK_OUT, 3L, "Rollback test");
        String idempotencyKey = UUID.randomUUID().toString();
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("integration-test-user");
        when(stockMovementMapper.stockMovementToStockMovementResponse(any(StockMovement.class), eq(productId)))
                .thenThrow(new IllegalStateException("Simulated mapper failure"));
        IllegalStateException exception = assertThrows(
                IllegalStateException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey));
        long inventoryQuantity = getInventoryQuantity(productId);
        long inventoryVersion = getInventoryVersion(productId);
        String userSubHash = sha256Hasher.hash("integration-test-user");
        String idempotencyKeyHash = sha256Hasher.hash(idempotencyKey);
        int stockMovements = getStockMovementsCount(productId);
        int idempotencyRecords = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? and idempotency_key_hash = ?",
                Integer.class,
                userSubHash, idempotencyKeyHash));
        assertEquals(10L, inventoryQuantity);
        assertEquals(0L, inventoryVersion);
        assertEquals(0, stockMovements);
        assertEquals(0, idempotencyRecords);
        assertEquals("Simulated mapper failure", exception.getMessage());
    }

    @Test
    public void createStockMovementSuccess() {
        long productId = dataPreparation();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(productId, StockMovementType.STOCK_OUT, 3L, "Successful stock-out test");
        String idempotencyKey = UUID.randomUUID().toString();
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("integration-test-user");
        stubStockMovementMapperForSuccess(productId);
        stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey);
        String userSubHash = sha256Hasher.hash("integration-test-user");
        String idempotencyKeyHash = sha256Hasher.hash(idempotencyKey);
        long inventoryQuantity = getInventoryQuantity(productId);
        long inventoryVersion = getInventoryVersion(productId);
        Map<String, Object> stockMovement = getStockMovementTypeInventoryVersionQuantityBeforeAfterAndChanged(productId);
        Map<String, Object> idempotencyRecord = getIdempotencyRecordWithStatusAndResponseStatus(userSubHash, idempotencyKeyHash);
        assertEquals(7L, inventoryQuantity);
        assertEquals(1L, inventoryVersion);
        assertEquals("STOCK_OUT", stockMovement.get("type"));
        assertEquals(1L, stockMovement.get("inventory_version"));
        assertEquals(10L, stockMovement.get("quantity_before"));
        assertEquals(7L, stockMovement.get("quantity_after"));
        assertEquals(-3L, stockMovement.get("quantity_changed"));
        assertEquals("COMPLETED", idempotencyRecord.get("status"));
        assertEquals(201, idempotencyRecord.get("response_status"));
    }

    @Test
    public void createStockMovementIdempotencyReplay() {
        long productId = dataPreparation();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(productId, StockMovementType.STOCK_OUT, 3L, "Successful stock-out test");
        String idempotencyKey = UUID.randomUUID().toString();
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("integration-test-user");
        stubStockMovementMapperForSuccess(productId);
        StockMovementResponse stockMovementResponse1 = stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey);
        long inventoryQuantity = getInventoryQuantity(productId);
        long inventoryVersion = getInventoryVersion(productId);
        assertEquals(7L, inventoryQuantity);
        assertEquals(1L, inventoryVersion);
        StockMovementResponse stockMovementResponse2 = stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey);
        String userSubHash = sha256Hasher.hash("integration-test-user");
        String idempotencyKeyHash = sha256Hasher.hash(idempotencyKey);
        long inventoryQuantityAfterSecondCall = getInventoryQuantity(productId);
        long inventoryVersionAfterSecondCall = getInventoryVersion(productId);
        int stockMovements = getStockMovementsCount(productId);
        Map<String, Object> idempotencyRecord = getIdempotencyRecordWithStatusAndResponseStatus(userSubHash, idempotencyKeyHash);
        assertEquals(7L, inventoryQuantityAfterSecondCall);
        assertEquals(1L, inventoryVersionAfterSecondCall);
        assertEquals(1, stockMovements);
        assertEquals("COMPLETED", idempotencyRecord.get("status"));
        assertEquals(201, idempotencyRecord.get("response_status"));
        assertEquals(stockMovementResponse1, stockMovementResponse2);
    }

    @Test
    public void createStockMovementSameIdempotencyKeyDifferentPayload() {
        long productId = dataPreparation();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(productId, StockMovementType.STOCK_OUT, 3L, "Successful stock-out test");
        String idempotencyKey = UUID.randomUUID().toString();
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("integration-test-user");
        stubStockMovementMapperForSuccess(productId);
        stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey);
        long inventoryQuantity = getInventoryQuantity(productId);
        long inventoryVersion = getInventoryVersion(productId);
        assertEquals(7L, inventoryQuantity);
        assertEquals(1L, inventoryVersion);
        StockMovementRequest stockMovementRequest1 = new StockMovementRequest(productId , StockMovementType.STOCK_IN, 4L, "Stock-in try");
        assertThrows(UnprocessableContentException.class, () -> stockMovementService.createStockMovement(stockMovementRequest1, idempotencyKey));
        String userSubHash = sha256Hasher.hash("integration-test-user");
        String idempotencyKeyHash = sha256Hasher.hash(idempotencyKey);
        long inventoryQuantityAfterSecondCall = getInventoryQuantity(productId);
        long inventoryVersionAfterSecondCall = getInventoryVersion(productId);
        int stockMovements = getStockMovementsCount(productId);
        Map<String, Object> idempotencyRecord = getIdempotencyRecordWithStatusAndResponseStatus(userSubHash, idempotencyKeyHash);
        assertEquals(inventoryQuantity, inventoryQuantityAfterSecondCall);
        assertEquals(inventoryVersion, inventoryVersionAfterSecondCall);
        assertEquals(1, stockMovements);
        assertEquals("COMPLETED", idempotencyRecord.get("status"));
        assertEquals(201, idempotencyRecord.get("response_status"));
    }

    @Test
    public void correctStockMovementSuccess() {
        long productId = dataPreparation();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(productId, StockMovementType.STOCK_OUT, 3L, "Successful stock-out test");
        String idempotencyKey = UUID.randomUUID().toString();
        when(currentUserProvider.getCurrentUserSubject()).thenReturn("integration-test-user");
        stubStockMovementMapperForSuccess(productId);
        StockMovementResponse stockMovementResponse = stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey);
        long inventoryQuantity = getInventoryQuantity(productId);
        long inventoryVersion = getInventoryVersion(productId);
        assertEquals(7L, inventoryQuantity);
        assertEquals(1L, inventoryVersion);
        String idempotencyKey1 = UUID.randomUUID().toString();
        CorrectionRequest correctionRequest = new CorrectionRequest(9L, "Quantity adjustment test");
        stockMovementService.correctStockMovement(stockMovementResponse.id(), correctionRequest, idempotencyKey1);
        String userSubHash = sha256Hasher.hash("integration-test-user");
        String idempotencyKeyHash = sha256Hasher.hash(idempotencyKey1);
        Map<String, Object> idempotencyRecord = getIdempotencyRecordWithStatusAndResponseStatus(userSubHash, idempotencyKeyHash);
        long inventoryQuantityAfterCorrection = getInventoryQuantity(productId);
        long inventoryVersionAfterCorrection = getInventoryVersion(productId);
        int numberOfStockMovements = getStockMovementsCount(productId);
        List<Map<String, Object>> stockMovementsForProduct = jdbcTemplate.queryForList(
                "SELECT sm.id AS stock_movement_id, sm.type, sm.quantity_before, sm.quantity_after, sm.correction_of_id FROM inventory.stock_movements sm " +
                        "JOIN inventory.inventory i ON i.id = sm.inventory_id WHERE i.product_id = ? ORDER BY sm.id",
                productId
        );
        assertEquals(9L, inventoryQuantityAfterCorrection);
        assertEquals(2L, inventoryVersionAfterCorrection);
        assertEquals(2, numberOfStockMovements);
        assertEquals("STOCK_OUT", stockMovementsForProduct.getFirst().get("type"));
        assertEquals(10L, stockMovementsForProduct.getFirst().get("quantity_before"));
        assertEquals(7L, stockMovementsForProduct.getFirst().get("quantity_after"));
        assertEquals("ADJUSTMENT", stockMovementsForProduct.get(1).get("type"));
        assertEquals(7L, stockMovementsForProduct.get(1).get("quantity_before"));
        assertEquals(9L, stockMovementsForProduct.get(1).get("quantity_after"));
        assertEquals(stockMovementsForProduct.getFirst().get("stock_movement_id"), stockMovementsForProduct.get(1).get("correction_of_id"));
        assertEquals("COMPLETED", idempotencyRecord.get("status"));
        assertEquals(201, idempotencyRecord.get("response_status"));
    }

    private void stubStockMovementMapperForSuccess(long productId) {
        when(stockMovementMapper.stockMovementToStockMovementResponse(any(StockMovement.class), eq(productId)))
                .thenAnswer(invocation -> {
                    StockMovement movement = invocation.getArgument(0);
                    return new StockMovementResponse(
                            movement.getId(),
                            productId,
                            movement.getInventoryVersion(),
                            movement.getStockMovementType(),
                            movement.getQuantityBefore(),
                            movement.getQuantityAfter(),
                            movement.getQuantityChanged(),
                            movement.getReason(),
                            movement.getCreatedAt(),
                            movement.getCorrectionOfId()
                    );
                });
    }

    private long getInventoryQuantity(long productId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT quantity FROM inventory.inventory WHERE product_id = ?",
                Long.class,
                productId));
    }

    private long getInventoryVersion(long productId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT version FROM inventory.inventory WHERE product_id = ?",
                Long.class,
                productId));
    }

    private int getStockMovementsCount(long productId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.stock_movements sm JOIN inventory.inventory i ON i.id = sm.inventory_id WHERE i.product_id = ?",
                Integer.class,
                productId));
    }

    private Map<String, Object> getStockMovementTypeInventoryVersionQuantityBeforeAfterAndChanged(long productId) {
        return jdbcTemplate.queryForMap(
                "SELECT sm.type, sm.inventory_version, sm.quantity_before, sm.quantity_after, sm.quantity_changed FROM inventory.stock_movements sm " +
                        "JOIN inventory.inventory i ON i.id = sm.inventory_id WHERE i.product_id = ?",
                productId
        );
    }

    private Map<String, Object> getIdempotencyRecordWithStatusAndResponseStatus(String userSubHash, String idempotencyKeyHash) {
        return jdbcTemplate.queryForMap(
                "SELECT status, response_status FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                userSubHash, idempotencyKeyHash
        );
    }
}