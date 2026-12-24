package com.inventory.supplier.repository;

import com.inventory.supplier.entity.Supplier;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("SELECT s FROM Supplier s WHERE s.active = :active AND (:name = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))) " +
            "AND (:email = '' OR LOWER(s.email) LIKE LOWER(CONCAT('%', :email, '%')))")
    Page<Supplier> findSupplierUsingFilters(@Param("active") boolean active, @Param("name") String name, @Param("email") String email, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Supplier s WHERE s.id = :supplierId")
    Optional<Supplier> findByIdAndLock(@Param("supplierId") Long supplierId);

    long countByActiveTrue();
}