package com.inventory.supplier.api;

public interface SupplierLock {

    SupplierLockSnapshot lockSupplierForUpdate(Long supplierId);
}