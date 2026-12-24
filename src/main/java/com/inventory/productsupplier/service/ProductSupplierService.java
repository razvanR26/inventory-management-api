package com.inventory.productsupplier.service;

import com.inventory.common.exception.*;
import com.inventory.product.api.ProductLock;
import com.inventory.product.api.ProductLockSnapshot;
import com.inventory.product.api.ProductLookup;
import com.inventory.productsupplier.dto.response.ProductSupplierResponse;
import com.inventory.productsupplier.entity.ProductSupplier;
import com.inventory.productsupplier.mapper.ProductSupplierMapper;
import com.inventory.productsupplier.repository.ProductSupplierRepository;
import com.inventory.supplier.api.SupplierLock;
import com.inventory.supplier.api.SupplierLockSnapshot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class ProductSupplierService {

    private final ProductSupplierRepository productSupplierRepository;
    private final ProductSupplierMapper productSupplierMapper;
    private final ProductLock productLock;
    private final SupplierLock supplierLock;
    private final ProductLookup productLookup;

    public ProductSupplierService(ProductSupplierRepository productSupplierRepository, ProductSupplierMapper productSupplierMapper,
                                  ProductLock productLock, SupplierLock supplierLock, ProductLookup productLookup) {
        this.productSupplierRepository = productSupplierRepository;
        this.productSupplierMapper = productSupplierMapper;
        this.productLock = productLock;
        this.supplierLock = supplierLock;
        this.productLookup = productLookup;
    }

    @Transactional
    public ProductSupplierResponse createProductSupplierAssociation(Long productId, Long supplierId, BigDecimal purchasePrice) {
        ProductLockSnapshot productSnapshot = productLock.lockProductForUpdate(productId);
        SupplierLockSnapshot supplierSnapshot = supplierLock.lockSupplierForUpdate(supplierId);
        if(!productSnapshot.active()) {
            throw new InvalidRequestException("Cannot create a product-supplier association for an inactive product");
        }
        if(!supplierSnapshot.active()) {
            throw new InvalidRequestException("Cannot create a product-supplier association for an inactive supplier");
        }
        if(productSupplierRepository.existsByProductIdAndSupplierIdAndActiveTrue(productId, supplierId)) {
            throw new EntityAlreadyExistsException("An active association for this productId and supplierId already exists");
        }
        ProductSupplier newProductSupplier = new ProductSupplier(productId, supplierId, purchasePrice);
        ProductSupplier managedProductSupplier = productSupplierRepository.save(newProductSupplier);
        return productSupplierMapper.productSupplierToProductSupplierResponse(managedProductSupplier);
    }

    @Transactional(readOnly = true)
    public Page<ProductSupplierResponse> findProductSuppliersUsingFilters(Long productId, int page, int size, Boolean active, Long supplierId, String sortProperties) {
        if(!productLookup.productExists(productId)) {
            throw new ResourceNotFoundException("A product with that id does not exist");
        }
        if(sortProperties.isBlank()) {
            throw new InvalidSortException("Sort cannot be blank");
        }
        if(sortProperties.indexOf(",") != sortProperties.lastIndexOf(",")) {
            throw new InvalidSortException("Cannot send multiple sortProperties options, only field,direction");
        }
        String[] parts = sortProperties.toLowerCase(Locale.ROOT).split(",", -1);
        String field;
        String direction;
        for(int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].strip();
        }
        if(parts.length == 2) {
            if(parts[0].isBlank() || parts[1].isBlank()) {
                throw new InvalidSortException("Cannot send empty value before or after ','");
            }
            if(!parts[1].equals("asc") && !parts[1].equals("desc")) {
                throw new InvalidSortException("Only valid directions are asc or desc");
            }
            field = parts[0];
            direction = parts[1];
        } else {
            field = parts[0];
            direction = "asc";
        }
        if(!field.equals("id") && !field.equals("supplierid")) {
            throw new InvalidSortException("Sort field is invalid");
        }
        if(field.equals("supplierid")) {
            field = "supplierId";
        }
        Sort.Direction sortDirection;
        if(direction.equals("asc")) {
            sortDirection = Sort.Direction.ASC;
        } else sortDirection = Sort.Direction.DESC;
        Sort sort = Sort.by(sortDirection, field);
        if(!field.equals("id")) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ProductSupplier> productSupplierPage = productSupplierRepository.findProductSuppliersUsingFilters(productId, active, supplierId, pageable);
        return productSupplierPage.map(productSupplierMapper::productSupplierToProductSupplierResponse);
    }

    @Transactional(readOnly = true)
    public ProductSupplierResponse findIndividualAssociationForProduct(Long productId, Long productSupplierId) {
        ProductSupplier existingProductSupplier = productSupplierRepository.findByIdAndProductId(productSupplierId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("The association with the productSupplierId does not exist for the productId"));
        return productSupplierMapper.productSupplierToProductSupplierResponse(existingProductSupplier);
    }

    @Transactional
    public ProductSupplierResponse closeProductSupplierAssociation(Long productSupplierId, Long productId) {
        productLock.lockProductForUpdate(productId);
        ProductSupplier existingProductSupplier = productSupplierRepository.findByIdAndProductId(productSupplierId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("The association with the productSupplierId does not exist for the productId"));
        if(!existingProductSupplier.isActive()) {
            throw new EntityAlreadyDeactivatedException("The association with the productSupplierId is already closed");
        }
        long productSupplierAssociations = productSupplierRepository.countByProductIdAndActiveTrue(productId);
        if(productSupplierAssociations <= 1) {
            throw new InvalidRequestException("Cannot deactivate this product-supplier association because the product will remain without active suppliers");
        }
        existingProductSupplier.close(Instant.now());
        return productSupplierMapper.productSupplierToProductSupplierResponse(existingProductSupplier);
    }

    @Transactional
    public void closeAllProductSupplierAssociations(Long productId) {
        productLock.lockProductForUpdate(productId);
        List<ProductSupplier> existingActiveAssociations = productSupplierRepository.findAllByProductIdAndActiveTrue(productId);
        Instant closeTime = Instant.now();
        for(ProductSupplier association: existingActiveAssociations) {
            association.close(closeTime);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsActiveAssociationsForSupplier(Long supplierId) {
        return productSupplierRepository.existsBySupplierIdAndActiveTrue(supplierId);
    }
}