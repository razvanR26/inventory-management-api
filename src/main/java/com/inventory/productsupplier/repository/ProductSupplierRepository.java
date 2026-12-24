package com.inventory.productsupplier.repository;

import com.inventory.productsupplier.entity.ProductSupplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductSupplierRepository extends JpaRepository<ProductSupplier, Long> {

    boolean existsByProductIdAndSupplierIdAndActiveTrue(Long productId, Long supplierId);

    @Query("SELECT ps FROM ProductSupplier ps WHERE ps.productId = :productId AND (:active IS NULL OR ps.active = :active) AND (:supplierId IS NULL OR ps.supplierId = :supplierId)")
    Page<ProductSupplier> findProductSuppliersUsingFilters(@Param("productId") Long productId, @Param("active") Boolean active, @Param("supplierId") Long supplierId, Pageable pageable);

    Optional<ProductSupplier> findByIdAndProductId(Long productSupplierId, Long productId);

    long countByProductIdAndActiveTrue(Long productId);

    List<ProductSupplier> findAllByProductIdAndActiveTrue(Long productId);

    boolean existsBySupplierIdAndActiveTrue(Long supplierId);
}