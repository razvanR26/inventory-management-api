package com.inventory.product.repository;

import com.inventory.product.api.ProductSummarySnapshot;
import com.inventory.product.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findProductBySku(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    @Query("SELECT p FROM Product p WHERE p.active = :active AND (:sku = '' OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :sku, '%'))) AND (:name = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')))" +
            " AND ((:minPrice IS NULL OR p.price >= :minPrice) AND (:maxPrice IS NULL or p.price <= :maxPrice)) AND (:categoryId IS NULL OR p.categoryId = :categoryId)")
    Page<Product> findProductsUsingFilters(@Param("active") boolean active, @Param("sku") String sku, @Param("name") String name,
                                           @Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice, @Param("categoryId") Long categoryId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :productId")
    Optional<Product> findByIdAndLock(@Param("productId") Long productId);

    @Query("SELECT p.minStock FROM Product p WHERE p.id = :productId")
    Optional<Long> findMinStockByProductId(@Param("productId") Long productId);

    @Query("SELECT p.id, p.minStock, p.active FROM Product p WHERE p.id IN :productIds")
    List<ProductSummarySnapshot> findProductSummaries(@Param("productIds") Collection<Long> productIds);

    long countByActiveTrue();
}