package com.inventory.stockmovement.repository;

import com.inventory.stockmovement.entity.StockMovement;
import com.inventory.stockmovement.enums.StockMovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    boolean existsByCorrectionOfId(Long correctionOfId);

    @Query("SELECT sm FROM StockMovement sm WHERE (:inventoryId IS NULL OR sm.inventoryId = :inventoryId) AND (:movementType IS NULL OR sm.stockMovementType = :movementType) " +
            "AND (:createdBy = '' OR sm.createdBy = :createdBy) AND (CAST(:fromDate AS Instant) IS NULL OR sm.createdAt >= :fromDate) AND (CAST(:toDate AS Instant) IS NULL OR sm.createdAt < :toDate)")
    Page<StockMovement> findStockMovementUsingFilters(@Param("inventoryId") Long inventoryId, @Param("movementType") StockMovementType movementType,
                                                      @Param("createdBy") String createdBy, @Param("fromDate") Instant fromDate, @Param("toDate") Instant toDate, Pageable pageable);
}