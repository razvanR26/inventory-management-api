package com.inventory.inventory.service;

import com.inventory.common.exception.EntityAlreadyExistsException;
import com.inventory.common.exception.InvalidSortException;
import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.inventory.dto.response.InventoryResponse;
import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.enums.StockStatus;
import com.inventory.inventory.mapper.InventoryMapper;
import com.inventory.inventory.repository.InventoryRepository;
import com.inventory.inventory.repository.projection.InventoryListProjection;
import com.inventory.product.api.ProductLookup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryMapper inventoryMapper;
    private final ProductLookup productLookup;

    public InventoryService(InventoryRepository inventoryRepository, InventoryMapper inventoryMapper, ProductLookup productLookup) {
        this.inventoryRepository = inventoryRepository;
        this.inventoryMapper = inventoryMapper;
        this.productLookup = productLookup;
    }

    @Transactional
    public void createInventory(Long productId) {
        if(inventoryRepository.existsByProductId(productId)) {
            throw new EntityAlreadyExistsException("An inventory for this product already exists");
        }
        Inventory newInventory = new Inventory(productId);
        inventoryRepository.save(newInventory);
    }

    @Transactional(readOnly = true)
    public InventoryResponse findInventoryByProductId(Long productId) {
        Inventory existingInventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("An inventory for that productId does not exist"));
        Long minStock = productLookup.findMinStockByProductId(productId);
        StockStatus stockStatus = determineStockStatus(minStock, existingInventory.getQuantity());
        return inventoryMapper.inventoryToInventoryResponse(existingInventory, stockStatus);
    }

    @Transactional(readOnly = true)
    public Page<InventoryResponse> findInventoryUsingFilters(int page, int size, String sku, String name, Long categoryId, Long supplierId, boolean active, StockStatus stockStatus, String sortProperties) {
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
        String stringStockStatus = stockStatus == null ? null : stockStatus.name();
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
        if(!field.equals("productid") && !field.equals("sku") && !field.equals("name") && !field.equals("quantity") && !field.equals("updatedat")) {
            throw new InvalidSortException("Sort field is invalid");
        }
        switch (field) {
            case "productid" -> field = "product_id";
            case "sku" -> field = "sku";
            case "name" -> field = "name";
            case "quantity" -> field = "quantity";
            case "updatedat" -> field = "updated_at";
        }
        Pageable pageable = PageRequest.of(page, size);
        Page<InventoryListProjection> inventoryProjection = inventoryRepository.findInventoryUsingFilters(sku, name, categoryId, supplierId, active, stringStockStatus, field, direction, pageable);
        return inventoryProjection.map((projection) -> {
            StockStatus status = determineStockStatus(projection.getMinStock(), projection.getQuantity());
            return inventoryMapper.inventoryProjectionToInventoryResponse(projection, status);
        });
    }

    private StockStatus determineStockStatus(Long minStock, Long quantity) {
        StockStatus stockStatus;
        if(quantity == 0) {
            stockStatus = StockStatus.OUT_OF_STOCK;
        }
        else if(quantity <= minStock) {
            stockStatus = StockStatus.LOW_STOCK;
        } else stockStatus = StockStatus.IN_STOCK;
        return stockStatus;
    }
}