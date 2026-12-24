package com.inventory.integration;

import com.inventory.common.exception.InvalidRequestException;
import com.inventory.inventory.api.InventoryCreator;
import com.inventory.product.dto.request.ProductCreateRequest;
import com.inventory.product.dto.response.ProductResponse;
import com.inventory.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
public class ProductIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private InventoryCreator inventoryCreator;

    private TestDataProductIntegration dataPreparation() {
        UUID randomUuid = UUID.randomUUID();
        String categoryName = "Furniture" + randomUuid;
        String supplierName = "Furniture Company" + randomUuid;
        long categoryId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.categories (name) VALUES (?) RETURNING id",
                Long.class,
                categoryName));
        long supplierId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "INSERT INTO inventory.suppliers (name) VALUES (?) RETURNING id",
                Long.class,
                supplierName
        ));
        return new TestDataProductIntegration(categoryId, supplierId);
    }

    @Test
    public void createProductSuccess() {
        TestDataProductIntegration testData = dataPreparation();
        long categoryId = testData.categoryId();
        long supplierId = testData.supplierId();
        UUID randomUuid = UUID.randomUUID();
        String sku = "SKU-";
        String skuRandomPart = randomUuid.toString();
        skuRandomPart = skuRandomPart.replace("-", "");
        skuRandomPart = skuRandomPart.toUpperCase(Locale.ROOT);
        skuRandomPart = skuRandomPart.substring(0, 26);
        sku = sku + skuRandomPart;
        String productName = "Chair" + randomUuid;
        BigDecimal price = BigDecimal.valueOf(100);
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        ProductCreateRequest productCreateRequest = new ProductCreateRequest(sku, productName, null, price, 5L, categoryId, supplierId, purchasePrice);
        ProductResponse productResponse = productService.createProduct(productCreateRequest);
        Map<String, Object> productData = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT id, sku, name, price, min_stock, category_id FROM inventory.products WHERE id = ?",
                productResponse.id()));
        long productId = (long) productData.get("id");
        Map<String, Object> productSupplierData = Objects.requireNonNull(jdbcTemplate.queryForMap(
                "SELECT product_id, supplier_id, purchase_price FROM inventory.product_supplier WHERE product_id = ? AND supplier_id = ?",
                productId, supplierId));
        long inventoryQuantity = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT quantity FROM inventory.inventory WHERE product_id = ?",
                Long.class,
                productId
        ));
        assertEquals(sku, productData.get("sku"));
        assertEquals(productName, productData.get("name"));
        assertEquals(0, price.compareTo((BigDecimal) productData.get("price")));
        assertEquals(5L, productData.get("min_stock"));
        assertEquals(categoryId, productData.get("category_id"));
        assertEquals(productId, productSupplierData.get("product_id"));
        assertEquals(supplierId, productSupplierData.get("supplier_id"));
        assertEquals(0, purchasePrice.compareTo((BigDecimal) productSupplierData.get("purchase_price")));
        assertEquals(0L, inventoryQuantity);
    }

    @Test
    public void createProductRollback() {
        TestDataProductIntegration testData = dataPreparation();
        long categoryId = testData.categoryId();
        long supplierId = testData.supplierId();
        UUID randomUuid = UUID.randomUUID();
        String sku = "SKU-";
        String skuRandomPart = randomUuid.toString();
        skuRandomPart = skuRandomPart.replace("-", "");
        skuRandomPart = skuRandomPart.toUpperCase(Locale.ROOT);
        skuRandomPart = skuRandomPart.substring(0, 26);
        sku = sku + skuRandomPart;
        String productName = "Chair" + randomUuid;
        BigDecimal price = BigDecimal.valueOf(100);
        BigDecimal purchasePrice = BigDecimal.valueOf(90);
        ProductCreateRequest productCreateRequest = new ProductCreateRequest(sku, productName, null, price, 5L, categoryId, supplierId, purchasePrice);
        doThrow(new InvalidRequestException("test exception")).when(inventoryCreator).createInventory(anyLong());
        assertThrows(InvalidRequestException.class, () -> productService.createProduct(productCreateRequest));
        int productNumber = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.products WHERE sku = ?",
                Integer.class,
                sku
        ));
        int productSupplierNumber = Objects.requireNonNull((jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.product_supplier ps JOIN inventory.products p ON p.id = ps.product_id WHERE p.sku = ?",
                Integer.class,
                sku
        )));
        int inventoryNumber = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.inventory i JOIN inventory.products p ON p.id = i.product_id WHERE p.sku = ?",
                Integer.class,
                sku
        ));
        assertEquals(0, productNumber);
        assertEquals(0, productSupplierNumber);
        assertEquals(0, inventoryNumber);
    }
}