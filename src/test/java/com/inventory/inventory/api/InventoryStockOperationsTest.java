package com.inventory.inventory.api;

import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.repository.InventoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryStockOperationsTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private InventoryStockOperationsImpl inventoryStockOperations;

    @Test
    public void updateQuantityRejectsStaleExpectedVersion() {
        Inventory inventory = mock(Inventory.class);
        when(inventory.getVersion()).thenReturn(2L);
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));
        assertThrows(OptimisticLockingFailureException.class, () -> inventoryStockOperations.updateQuantity(1L, 10L, 1L));
        verify(inventoryRepository, never()).flush();
    }

    @Test
    public void updateQuantityTest() {
        Inventory inventory = spy(new Inventory(1L));
        doReturn(1L).when(inventory).getVersion();
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));
        inventoryStockOperations.updateQuantity(1L, 10L, 1L);
        verify(inventoryRepository, times(1)).flush();
        assertEquals(10L, inventory.getQuantity());
    }
}