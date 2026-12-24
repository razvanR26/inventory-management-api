package com.inventory.inventory.repository;

import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.repository.projection.InventoryListProjection;
import com.inventory.inventory.repository.projection.InventoryProductIdProjection;
import com.inventory.inventory.repository.projection.InventorySummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    boolean existsByProductId(Long productId);

    Optional<Inventory> findByProductId(Long productId);

    @Query(value = "SELECT i.id, i.product_id AS \"productId\", i.quantity, i.version, i.updated_at AS \"updatedAt\", p.min_stock AS \"minStock\" " +
            "FROM inventory.inventory i JOIN inventory.products p ON p.id = i.product_id " +
            "WHERE (:sku = '' OR LOWER(p.sku) = LOWER(:sku)) AND (:name = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND (:categoryId IS NULL OR p.category_id = :categoryId) " +
            "AND (:supplierId IS NULL OR EXISTS(SELECT 1 FROM inventory.product_supplier ps WHERE ps.product_id = p.id AND ps.supplier_id = :supplierId AND ps.active = TRUE)) AND (p.active = :active) " +
            "AND (:stockStatus IS NULL OR CASE WHEN i.quantity = 0 THEN 'OUT_OF_STOCK' WHEN i.quantity <= p.min_stock THEN 'LOW_STOCK' ELSE 'IN_STOCK' END = :stockStatus) " +
            "ORDER BY CASE WHEN :direction = 'asc' AND :field = 'product_id' THEN i.product_id WHEN :direction = 'asc' AND :field = 'quantity' THEN i.quantity END ASC, " +
            "CASE WHEN :direction = 'desc' AND :field = 'product_id' THEN i.product_id WHEN :direction = 'desc' AND :field = 'quantity' THEN i.quantity END DESC, " +
            "CASE WHEN :direction = 'asc' AND :field = 'sku' THEN p.sku WHEN :direction = 'asc' AND :field = 'name' THEN p.name END ASC, " +
            "CASE WHEN :direction = 'desc' AND :field = 'sku' THEN p.sku WHEN :direction = 'desc' AND :field = 'name' THEN p.name END DESC, " +
            "CASE WHEN :direction = 'asc' AND :field = 'updated_at' THEN i.updated_at END ASC, CASE WHEN :direction = 'desc' AND :field = 'updated_at' THEN i.updated_at END DESC, " +
            "i.id ASC",
            countQuery = "SELECT COUNT(*) FROM inventory.inventory i JOIN inventory.products p ON p.id = i.product_id " +
                    "WHERE (:sku = '' OR LOWER(p.sku) = LOWER(:sku)) AND (:name = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND (:categoryId IS NULL OR p.category_id = :categoryId) " +
                    "AND (:supplierId IS NULL OR EXISTS(SELECT 1 FROM inventory.product_supplier ps WHERE ps.product_id = p.id AND ps.supplier_id = :supplierId AND ps.active = TRUE)) AND (p.active = :active) " +
                    "AND (:stockStatus IS NULL OR CASE WHEN i.quantity = 0 THEN 'OUT_OF_STOCK' WHEN i.quantity <= p.min_stock THEN 'LOW_STOCK' ELSE 'IN_STOCK' END = :stockStatus)",
            nativeQuery = true)
    Page<InventoryListProjection> findInventoryUsingFilters(@Param("sku") String sku, @Param("name") String name, @Param("categoryId") Long categoryId,
                                                            @Param("supplierId") Long supplierId, @Param("active") boolean active, @Param("stockStatus") String stockStatus,
                                                            @Param("field") String field, @Param("direction") String direction, Pageable pageable);

    @Query("SELECT i.id as inventoryId, i.productId as productId FROM Inventory i WHERE i.id IN :inventoryIds")
    List<InventoryProductIdProjection> findProductIdsByInventoryIds(@Param("inventoryIds") Collection<Long> inventoryIds);

    @Query("SELECT i.productId FROM Inventory i WHERE i.id = :inventoryId")
    Optional<Long> findProductIdByInventoryId(@Param("inventoryId") Long inventoryId);

    @Query("SELECT i.id FROM Inventory i WHERE i.productId = :productId")
    Optional<Long> findInventoryIdByProductId(@Param("productId") Long productId);

    @Query("SELECT i.productId as productId, i.quantity as quantity FROM Inventory i")
    List<InventorySummaryProjection> findProductIdAndQuantityForSummary();
}