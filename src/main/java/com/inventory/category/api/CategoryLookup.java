package com.inventory.category.api;

public interface CategoryLookup {

    void validateActiveCategory(Long categoryId);

    long countActiveCategories();
}