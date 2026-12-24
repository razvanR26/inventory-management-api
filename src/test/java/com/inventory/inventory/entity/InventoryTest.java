package com.inventory.inventory.entity;

import com.inventory.common.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class InventoryTest {

    @Test
    public void testUpdateQuantityFromEntityForNullQuantity() {
        Inventory inventory = new Inventory(1L);
        inventory.updateQuantity(10L);
        assertThrows(InvalidRequestException.class, () -> inventory.updateQuantity(null));
        assertEquals(10L, inventory.getQuantity());
    }

    @Test
    public void quantityLimitsTested() {
        Inventory inventory1 = new Inventory(1L);
        Inventory inventory2 = new Inventory(2L);
        inventory1.updateQuantity(0L);
        inventory2.updateQuantity(1_000_000L);
        assertEquals(0L, inventory1.getQuantity());
        assertEquals(1_000_000L, inventory2.getQuantity());
    }

    @Test
    public void updateQuantityRejectsQuantityAboveMaximum() {
        Inventory inventory = new Inventory(1L);
        inventory.updateQuantity(10L);
        assertThrows(InvalidRequestException.class, () -> inventory.updateQuantity(1_000_001L));
        assertEquals(10L, inventory.getQuantity());
    }

    @Test
    public void updateQuantityRejectsNegativeQuantity() {
        Inventory inventory = new Inventory(1L);
        inventory.updateQuantity(10L);
        assertThrows(InvalidRequestException.class, () -> inventory.updateQuantity(-1L));
        assertEquals(10L, inventory.getQuantity());
    }
}