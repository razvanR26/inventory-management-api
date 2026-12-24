package com.inventory.supplier.api;

import com.inventory.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SupplierLookupImpl implements SupplierLookup {

    private final SupplierRepository supplierRepository;

    public SupplierLookupImpl(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public long countActiveSuppliers() {
        return supplierRepository.countByActiveTrue();
    }
}