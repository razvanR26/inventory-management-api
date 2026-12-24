package com.inventory.product.service;

import com.inventory.category.api.CategoryLookup;
import com.inventory.common.exception.*;
import com.inventory.inventory.api.InventoryCreator;
import com.inventory.product.dto.request.ProductActivateRequest;
import com.inventory.product.dto.request.ProductCreateRequest;
import com.inventory.product.dto.request.ProductPatchRequest;
import com.inventory.product.dto.response.ProductResponse;
import com.inventory.product.entity.Product;
import com.inventory.product.mapper.ProductMapper;
import com.inventory.product.repository.ProductRepository;
import com.inventory.productsupplier.api.ProductSupplierAssociationManager;
import jakarta.validation.Validator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final CategoryLookup categoryLookup;
    private final Validator validator;
    private final ProductSupplierAssociationManager productSupplierAssociationManager;
    private final InventoryCreator inventoryCreator;

    public ProductService(ProductRepository productRepository, ProductMapper productMapper, CategoryLookup categoryLookup, Validator validator,
                          ProductSupplierAssociationManager productSupplierAssociationManager, InventoryCreator inventoryCreator) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.categoryLookup = categoryLookup;
        this.validator = validator;
        this.productSupplierAssociationManager = productSupplierAssociationManager;
        this.inventoryCreator = inventoryCreator;
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest productCreateRequest) {
        if(!productCreateRequest.sku().matches("^[A-Z\\d-]+$")) {
            throw new InvalidRequestException("Sent sku does not have a valid format");
        }
        if(productRepository.existsBySkuIgnoreCase(productCreateRequest.sku())) {
            throw new EntityAlreadyExistsException("A product with that sku already exists");
        }
        categoryLookup.validateActiveCategory(productCreateRequest.categoryId());
        Product newProduct = new Product();
        newProduct.setSku(productCreateRequest.sku());
        newProduct.setName(productCreateRequest.name());
        newProduct.setDescription(productCreateRequest.description());
        newProduct.setPrice(productCreateRequest.price());
        newProduct.setMinStock(productCreateRequest.minStock());
        newProduct.setCategoryId(productCreateRequest.categoryId());
        Product managedProduct = productRepository.save(newProduct);
        productSupplierAssociationManager.createProductSupplier(managedProduct.getId(), productCreateRequest.supplierId(), productCreateRequest.purchasePrice());
        inventoryCreator.createInventory(managedProduct.getId());
        return productMapper.productToProductResponse(managedProduct);
    }

    @Transactional(readOnly = true)
    public ProductResponse findProductById(Long id) {
        return productMapper.productToProductResponse(findProductByIdOrThrow(id));
    }

    @Transactional(readOnly = true)
    public ProductResponse findProductBySku(String sku) {
        sku = sku.toUpperCase(Locale.ROOT).strip();
        if(!sku.matches("^[A-Z\\d-]+$")) {
            throw new InvalidRequestException("Sent sku does not have a valid format");
        }
        return productMapper.productToProductResponse(productRepository.findProductBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("A product with that sku does not exist")));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> findProductsUsingFilters(int page, int size, boolean active, String sku, String name, BigDecimal minPrice, BigDecimal maxPrice, Long categoryId, String sortProperties) {
        if(sku == null) {
            sku = "";
        } else {
            sku = sku.toUpperCase(Locale.ROOT).strip();
        }
        if(name == null) {
            name = "";
        } else {
            name = name.strip();
        }
        if(minPrice != null && maxPrice != null) {
            if(minPrice.compareTo(maxPrice) > 0) {
                throw new InvalidPriceRangeException("MinPrice cannot be higher than maxPrice");
            }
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
        if(!field.equals("id") && !field.equals("sku") && !field.equals("name") && !field.equals("price") && !field.equals("createdat")) {
            throw new InvalidSortException("Sort field is invalid");
        }
        if(field.equals("createdat")) {
            field = "createdAt";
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
        Page<Product> productPage = productRepository.findProductsUsingFilters(active, sku, name, minPrice, maxPrice, categoryId , pageable);
        return productPage.map(productMapper::productToProductResponse);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductPatchRequest productPatchRequest) {
        Product productToUpdate = findProductByIdOrThrow(id);
        if(!productPatchRequest.getName().isPresent() && !productPatchRequest.getDescription().isPresent() && !productPatchRequest.getPrice().isPresent()
                && !productPatchRequest.getMinStock().isPresent() && !productPatchRequest.getCategoryId().isPresent()) {
            throw new InvalidRequestException("Cannot send an empty request");
        }
        String nameValue = productPatchRequest.getName().getValue();
        String descriptionValue = productPatchRequest.getDescription().getValue();
        BigDecimal priceValue = productPatchRequest.getPrice().getValue();
        Long minStockValue = productPatchRequest.getMinStock().getValue();
        Long categoryIdValue = productPatchRequest.getCategoryId().getValue();
        if(productPatchRequest.getName().isPresent()) {
            if(nameValue == null) {
                throw new InvalidRequestException("Name cannot be null");
            } else nameValue = nameValue.strip();
            if(nameValue.isBlank()) {
                throw new InvalidRequestException("Name cannot be empty");
            }
            if(nameValue.length() < 3 || nameValue.length() > 100) {
                throw new InvalidRequestException("Name must be between 3 and 100 characters");
            }
        }
        if(productPatchRequest.getDescription().isPresent()) {
            if(descriptionValue != null) {
                descriptionValue = descriptionValue.strip();
                if(descriptionValue.isBlank()) {
                    throw new InvalidRequestException("Sent description cannot be empty");
                }
                if(descriptionValue.length() > 500) {
                    throw new InvalidRequestException("Description cannot exceed 500 characters");
                }
            }
        }
        if(productPatchRequest.getPrice().isPresent()) {
            if(priceValue == null) {
                throw new InvalidRequestException("Price cannot be null");
            }
            if(priceValue.compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidRequestException("Price must be greater than zero");
            }
            if(!validator.validateValue(Product.class, "price", priceValue).isEmpty()) {
                throw new InvalidRequestException("Sent price does not have a valid format");
            }
        }
        if(productPatchRequest.getMinStock().isPresent()) {
            if(minStockValue == null) {
                throw new InvalidRequestException("MinStock cannot be null");
            }
            if(minStockValue.compareTo(0L) < 0) {
                throw new InvalidRequestException("MinStock cannot be negative");
            }
        }
        if(productPatchRequest.getCategoryId().isPresent()) {
            if(categoryIdValue == null) {
                throw new InvalidRequestException("CategoryId cannot be null");
            }
            if(categoryIdValue < 1) {
                throw new InvalidRequestException("CategoryId must be minimum 1");
            }
            categoryLookup.validateActiveCategory(categoryIdValue);
        }
        if(productPatchRequest.getName().isPresent()) {
            productToUpdate.setName(nameValue);
        }
        if(productPatchRequest.getDescription().isPresent()) {
            productToUpdate.setDescription(descriptionValue);
        }
        if(productPatchRequest.getPrice().isPresent()) {
            productToUpdate.setPrice(priceValue);
        }
        if(productPatchRequest.getMinStock().isPresent()) {
            productToUpdate.setMinStock(minStockValue);
        }
        if(productPatchRequest.getCategoryId().isPresent()) {
            productToUpdate.setCategoryId(categoryIdValue);
        }
        return productMapper.productToProductResponse(productToUpdate);
    }

    @Transactional
    public ProductResponse activateProduct(Long id, ProductActivateRequest productActivateRequest) {
        Product existingProduct = productRepository.findByIdAndLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("A product with that id does not exist"));
        if(existingProduct.isActive()) {
            throw new EntityAlreadyActiveException("Cannot activate an already active product");
        }
        existingProduct.activate();
        productSupplierAssociationManager.createProductSupplier(existingProduct.getId(), productActivateRequest.supplierId(), productActivateRequest.purchasePrice());
        return productMapper.productToProductResponse(existingProduct);
    }

    @Transactional
    public ProductResponse deactivateProduct(Long id) {
        Product existingProduct = productRepository.findByIdAndLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("A product with that id does not exist"));
        if(!existingProduct.isActive()) {
            throw new EntityAlreadyDeactivatedException("Cannot deactivate an already deactivated product");
        }
        existingProduct.deactivate();
        productSupplierAssociationManager.closeAllActiveAssociations(existingProduct.getId());
        return  productMapper.productToProductResponse(existingProduct);
    }

    private Product findProductByIdOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("A product with that id does not exist"));
    }
}