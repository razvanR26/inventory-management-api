package com.inventory.product.api;

public interface ProductLock {

    ProductLockSnapshot lockProductForUpdate(Long productId);
}