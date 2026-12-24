package com.inventory.productsupplier.api;

import com.inventory.productsupplier.service.ProductSupplierService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ProductSupplierAssociationManagerImpl implements ProductSupplierAssociationManager {

    private final ProductSupplierService productSupplierService;

    public ProductSupplierAssociationManagerImpl(ProductSupplierService productSupplierService) {
        this.productSupplierService = productSupplierService;
    }

    @Override
    public void createProductSupplier(Long productId, Long supplierId, BigDecimal purchasePrice) {
        productSupplierService.createProductSupplierAssociation(productId, supplierId, purchasePrice);
    }

    @Override
    public void closeAllActiveAssociations(Long productId) {
        productSupplierService.closeAllProductSupplierAssociations(productId);
    }

    @Override
    public boolean existsActiveAssociationsForSupplier(Long supplierId) {
        return productSupplierService.existsActiveAssociationsForSupplier(supplierId);
    }
}