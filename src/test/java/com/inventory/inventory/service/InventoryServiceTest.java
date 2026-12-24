package com.inventory.inventory.service;

import com.inventory.common.exception.EntityAlreadyExistsException;
import com.inventory.common.exception.InvalidSortException;
import com.inventory.inventory.dto.response.InventoryResponse;
import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.enums.StockStatus;
import com.inventory.inventory.mapper.InventoryMapperImpl;
import com.inventory.inventory.repository.InventoryRepository;
import com.inventory.product.api.ProductLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private ProductLookup productLookup;

    private final InventoryMapperImpl inventoryMapper = new InventoryMapperImpl();

    private InventoryService inventoryService;

    @BeforeEach
    public void serviceInitialization() {
        inventoryService = new InventoryService(inventoryRepository, inventoryMapper, productLookup);
    }

    @Test
    public void findByProductIdForOutOfStock() {
        Inventory inventory = new Inventory(1L);
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));
        when(productLookup.findMinStockByProductId(1L)).thenReturn(5L);
        InventoryResponse inventoryResponse = inventoryService.findInventoryByProductId(1L);
        assertEquals(StockStatus.OUT_OF_STOCK, inventoryResponse.stockStatus());
    }

    @Test
    public void findByProductIdForLowStock() {
        Inventory inventory = new Inventory(1L);
        inventory.updateQuantity(5L);
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));
        when(productLookup.findMinStockByProductId(1L)).thenReturn(5L);
        InventoryResponse inventoryResponse = inventoryService.findInventoryByProductId(1L);
        assertEquals(StockStatus.LOW_STOCK, inventoryResponse.stockStatus());
    }

    @Test
    public void findByProductIdForInStock() {
        Inventory inventory = new Inventory(1L);
        inventory.updateQuantity(10L);
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));
        when(productLookup.findMinStockByProductId(1L)).thenReturn(5L);
        InventoryResponse inventoryResponse = inventoryService.findInventoryByProductId(1L);
        assertEquals(StockStatus.IN_STOCK, inventoryResponse.stockStatus());
    }

    @Test
    public void findInventoryUsingFiltersInvalidSortOption() {
        String sortProperties = "inventoryId,asc";
        assertThrows(InvalidSortException.class, () -> inventoryService.findInventoryUsingFilters(5, 10, null, null,
                null, null, true, StockStatus.OUT_OF_STOCK, sortProperties));
        verifyNoInteractions(inventoryRepository);
    }

    @Test
    public void findInventoryUsingFiltersInvalidDirection() {
        String sortProperties = "updatedAt,random";
        assertThrows(InvalidSortException.class, () -> inventoryService.findInventoryUsingFilters(5, 10, null, null,
                null, null, true, StockStatus.OUT_OF_STOCK, sortProperties));
        verifyNoInteractions(inventoryRepository);
    }

    @Test
    public void findInventoryUsingFiltersValidFilters() {
        int page = 1;
        int size = 20;
        String sku = "  ab-123  ";
        String name = "  Widget Name  ";
        Long categoryId = 2L;
        Long supplierId = 3L;
        boolean active = true;
        StockStatus stockStatus = StockStatus.LOW_STOCK;
        String sortProperties = "updatedAt,desc";
        String field = "updated_at";
        String direction = "desc";
        when(inventoryRepository.findInventoryUsingFilters(anyString(), anyString(), anyLong(), anyLong(), anyBoolean(), anyString(), anyString(), anyString(), any())).thenReturn(Page.empty());
        inventoryService.findInventoryUsingFilters(page, size, sku, name, categoryId, supplierId, active, stockStatus, sortProperties);
        verify(inventoryRepository).findInventoryUsingFilters("AB-123", "Widget Name", categoryId, supplierId, active, stockStatus.name(), field, direction, PageRequest.of(page, size));
    }

    @Test
    public void inventoryAlreadyExists() {
        when(inventoryRepository.existsByProductId(1L)).thenReturn(true);
        assertThrows(EntityAlreadyExistsException.class, () -> inventoryService.createInventory(1L));
        verify(inventoryRepository, never()).save(any(Inventory.class));
    }
}