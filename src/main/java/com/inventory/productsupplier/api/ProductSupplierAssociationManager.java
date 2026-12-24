package com.inventory.productsupplier.api;

import java.math.BigDecimal;

public interface ProductSupplierAssociationManager {

    void createProductSupplier(Long productId, Long supplierId, BigDecimal purchasePrice);

    void closeAllActiveAssociations(Long productId);

    boolean existsActiveAssociationsForSupplier(Long supplierId);
}