package com.inventory.integration;

import com.inventory.common.exception.EntityAlreadyExistsException;
import com.inventory.common.exception.InvalidRequestException;
import com.inventory.productsupplier.dto.response.ProductSupplierResponse;
import com.inventory.productsupplier.service.ProductSupplierService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class ProductSupplierIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ProductSupplierService productSupplierService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TestDataProductSupplierIntegration dataPreparation() {
        UUID randomUuid = UUID.randomUUID();
        String categoryName = "Furniture" + randomUuid;
        String sku = "SKU-";
        String skuRandomPart = randomUuid.toString();
        skuRandomPart = skuRandomPart.replace("-", "");
        skuRandomPart = skuRandomPart.toUpperCase(Locale.ROOT);
        skuRandomPart = skuRandomPart.substring(0, 26);
        sku = sku + skuRandomPart;
        String productName = "Chair" + randomUuid;
        BigDecimal price = BigDecimal.valueOf(90);
        String supplier1Name = "Furniture Company1" + randomUuid;
        String supplier2Name = "Furniture Company2" + randomUuid;
        long categoryId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.categories (name) VALUES (?) RETURNING id",
                Long.class,
                categoryName));
        long productId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.products (sku, name, price, category_id) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class,
                sku, productName, price, categoryId
        ));
        long supplier1Id = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.suppliers (name) VALUES (?) RETURNING id",
                Long.class,
                supplier1Name
        ));
        long supplier2Id = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.suppliers (name) VALUES (?) RETURNING id",
                Long.class,
                supplier2Name
        ));
        return new TestDataProductSupplierIntegration(productId, supplier1Id, supplier2Id);
    }

    @Test
    public void closeProductSupplierAssociationSuccess() {
        TestDataProductSupplierIntegration testData = dataPreparation();
        long productId = testData.productId();
        long supplier1Id = testData.supplier1Id();
        long supplier2Id = testData.supplier2Id();
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        long firstAssociationId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                productId, supplier1Id, purchasePrice));
        long secondAssociationId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                productId, supplier2Id, purchasePrice));
        int associationsCount = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.product_supplier WHERE product_id = ? AND active = true",
                Integer.class,
                productId));
        assertEquals(2, associationsCount);
        productSupplierService.closeProductSupplierAssociation(secondAssociationId, productId);
        boolean validUntilVerification = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT (valid_until IS NOT NULL AND valid_until >= valid_from) FROM inventory.product_supplier WHERE id = ?",
                Boolean.class,
                secondAssociationId
        ));
        Map<String, Object> productSupplier1 = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, valid_from, valid_until FROM inventory.product_supplier WHERE id = ?",
                firstAssociationId));
        Map<String, Object> productSupplier2 = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, valid_from, valid_until FROM inventory.product_supplier WHERE id = ?",
                secondAssociationId));
        assertTrue((Boolean) productSupplier1.get("active"));
        assertNull(productSupplier1.get("valid_until"));
        assertFalse((Boolean) productSupplier2.get("active"));
        assertNotNull(productSupplier2.get("valid_until"));
        assertTrue(validUntilVerification);
    }

    @Test
    public void closeProductSupplierAssociationLastAssociation() {
        TestDataProductSupplierIntegration testData = dataPreparation();
        long productId = testData.productId();
        long supplier1Id = testData.supplier1Id();
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        long associationId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                productId, supplier1Id, purchasePrice));
        assertThrows(InvalidRequestException.class, () -> productSupplierService.closeProductSupplierAssociation(associationId, productId));
        Map<String, Object> association = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, valid_until FROM inventory.product_supplier WHERE id = ?",
                associationId));
        assertTrue((Boolean) association.get("active"));
        assertNull(association.get("valid_until"));
    }

    @Test
    public void closeAllProductSupplierAssociations() {
        TestDataProductSupplierIntegration testData = dataPreparation();
        long productId = testData.productId();
        long supplier1Id = testData.supplier1Id();
        long supplier2Id = testData.supplier2Id();
        String supplier3Name = "Furniture Company3" + UUID.randomUUID();
        long supplier3Id = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.suppliers (name) VALUES (?) RETURNING id",
                Long.class,
                supplier3Name
        ));
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        long firstAssociationId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                productId, supplier1Id, purchasePrice));
        long secondAssociationId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                productId, supplier2Id, purchasePrice));
        long thirdAssociationId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                productId, supplier3Id, purchasePrice));
        productSupplierService.closeProductSupplierAssociation(thirdAssociationId, productId);
        Map<String, Object> thirdAssociationGetAfterClose = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT valid_until FROM inventory.product_supplier WHERE id = ?",
                thirdAssociationId));
        assertNotNull(thirdAssociationGetAfterClose.get("valid_until"));
        int associationsCount = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.product_supplier WHERE product_id = ? AND active = true",
                Integer.class,
                productId));
        assertEquals(2, associationsCount);
        productSupplierService.closeAllProductSupplierAssociations(productId);
        Map<String, Object> productSupplier1 = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, valid_from, valid_until FROM inventory.product_supplier WHERE id = ?",
                firstAssociationId));
        Map<String, Object> productSupplier2 = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, valid_from, valid_until FROM inventory.product_supplier WHERE id = ?",
                secondAssociationId));
        Map<String, Object> productSupplier3 = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, valid_from, valid_until FROM inventory.product_supplier WHERE id = ?",
                thirdAssociationId));
        int associationsCount1 = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.product_supplier WHERE product_id = ? AND active = false",
                Integer.class,
                productId));
        assertEquals(3, associationsCount1);
        assertFalse((Boolean) productSupplier1.get("active"));
        assertNotNull(productSupplier1.get("valid_until"));
        assertFalse((Boolean) productSupplier2.get("active"));
        assertNotNull(productSupplier2.get("valid_until"));
        assertEquals(productSupplier1.get("valid_until"), productSupplier2.get("valid_until"));
        assertFalse((Boolean) productSupplier3.get("active"));
        assertEquals(productSupplier3.get("valid_until"), thirdAssociationGetAfterClose.get("valid_until"));
    }

    @Test
    public void duplicateAssociation() {
        TestDataProductSupplierIntegration testData = dataPreparation();
        long productId = testData.productId();
        long supplier1Id = testData.supplier1Id();
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        jdbcTemplate.update(
                "INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?)",
                productId, supplier1Id, purchasePrice);
        assertThrows(EntityAlreadyExistsException.class, () -> productSupplierService.createProductSupplierAssociation(productId, supplier1Id, purchasePrice));
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("INSERT INTO inventory.product_supplier (product_id, supplier_id, purchase_price) VALUES (?, ?, ?)",
                productId, supplier1Id, purchasePrice));
        int associationCount = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.product_supplier WHERE product_id = ? AND supplier_id = ? AND active = true",
                Integer.class,
                productId, supplier1Id
        ));
        assertEquals(1, associationCount);
    }

    @Test
    public void productOrSupplierInactive() {
        TestDataProductSupplierIntegration testData = dataPreparation();
        long productId = testData.productId();
        long supplier1Id = testData.supplier1Id();
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        jdbcTemplate.update("UPDATE inventory.products SET active = false WHERE id = ?",
                productId);
        assertThrows(InvalidRequestException.class, () -> productSupplierService.createProductSupplierAssociation(productId, supplier1Id, purchasePrice));
        jdbcTemplate.update("UPDATE inventory.products SET active = true WHERE id = ?",
                productId);
        jdbcTemplate.update("UPDATE inventory.suppliers SET active = false WHERE id = ?",
                supplier1Id);
        assertThrows(InvalidRequestException.class, () -> productSupplierService.createProductSupplierAssociation(productId, supplier1Id, purchasePrice));
        int associationCount = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.product_supplier WHERE product_id = ? AND supplier_id = ?",
                Integer.class,
                productId, supplier1Id
        ));
        assertEquals(0, associationCount);
    }

    @Test
    public void databasePreventUncontrolledUpdateOfProductSupplier() {
        TestDataProductSupplierIntegration testData = dataPreparation();
        long productId = testData.productId();
        long supplier1Id = testData.supplier1Id();
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        BigDecimal newPurchasePrice = BigDecimal.valueOf(95);
        ProductSupplierResponse productSupplierAssociation = productSupplierService.createProductSupplierAssociation(productId, supplier1Id, purchasePrice);
        DataAccessException exception = assertThrows(DataAccessException.class, () -> jdbcTemplate.update("UPDATE inventory.product_supplier SET purchase_price = ? WHERE id = ?",
                newPurchasePrice, productSupplierAssociation.id()));
        Map<String, Object> productSupplier = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT active, purchase_price FROM inventory.product_supplier WHERE id = ?",
                productSupplierAssociation.id()));
        assertTrue((Boolean) productSupplier.get("active"));
        assertEquals(0, purchasePrice.compareTo((BigDecimal) productSupplier.get("purchase_price")));
        SQLException sqlException = assertInstanceOf(
                SQLException.class,
                exception.getMostSpecificCause()
        );
        assertEquals("P0001", sqlException.getSQLState());
        assertTrue(sqlException.getMessage().contains("Cannot modify an active association"));
    }
}