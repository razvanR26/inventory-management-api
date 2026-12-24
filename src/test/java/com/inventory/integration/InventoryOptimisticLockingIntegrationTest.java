package com.inventory.integration;

import com.inventory.inventory.api.InventoryStockOperations;
import com.inventory.inventory.api.StockSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
public class InventoryOptimisticLockingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private InventoryStockOperations inventoryStockOperations;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager platformTransactionManager;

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
        long quantity = 10;
        long categoryId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.categories (name) VALUES (?) RETURNING id",
                Long.class,
                categoryName));
        long productId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.products (sku, name, price, category_id) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class,
                sku, productName, price, categoryId));
        jdbcTemplate.update(
                "INSERT INTO inventory.inventory (product_id, quantity) VALUES (?, ?)",
                productId, quantity);
        return productId;
    }

    @Test
    public void inventoryOptimisticLocking() {
        long productId = dataPreparation();
        TransactionTemplate transactionA = new TransactionTemplate(platformTransactionManager);
        TransactionTemplate transactionB = new TransactionTemplate(platformTransactionManager);
        transactionB.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        assertThrows(OptimisticLockingFailureException.class, () ->
                transactionA.executeWithoutResult(_ -> {
            StockSnapshot stockSnapshotA = inventoryStockOperations.getStockSnapshot(productId);
            assertEquals(10L, stockSnapshotA.quantity());
            assertEquals(0L, stockSnapshotA.version());
            transactionB.executeWithoutResult(_ -> {
                StockSnapshot stockSnapshotB = inventoryStockOperations.getStockSnapshot(productId);
                assertEquals(10L, stockSnapshotB.quantity());
                assertEquals(0L, stockSnapshotB.version());
                inventoryStockOperations.updateQuantity(productId, 12L, stockSnapshotB.version());
            });
            inventoryStockOperations.updateQuantity(productId, 15L, stockSnapshotA.version());
        }));
        long dbQuantity = Objects.requireNonNull(jdbcTemplate.queryForObject("SELECT quantity FROM inventory.inventory WHERE product_id = ?", Long.class, productId));
        long dbVersion = Objects.requireNonNull(jdbcTemplate.queryForObject("SELECT version FROM inventory.inventory WHERE product_id = ?", Long.class, productId));
        assertEquals(12L, dbQuantity);
        assertEquals(1L, dbVersion);
    }
}