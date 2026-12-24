package com.inventory.supplier.api;

import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.supplier.entity.Supplier;
import com.inventory.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SupplierLockImpl implements SupplierLock {

    private final SupplierRepository supplierRepository;

    public SupplierLockImpl(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public SupplierLockSnapshot lockSupplierForUpdate(Long supplierId) {
        Supplier existingSupplier = supplierRepository.findByIdAndLock(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("A supplier with that id does not exist"));
        return new SupplierLockSnapshot(existingSupplier.isActive());
    }
}