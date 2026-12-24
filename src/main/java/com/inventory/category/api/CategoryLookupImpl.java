package com.inventory.category.api;

import com.inventory.category.service.CategoryService;
import org.springframework.stereotype.Component;

@Component
public class CategoryLookupImpl implements CategoryLookup {

    private final CategoryService categoryService;

    public CategoryLookupImpl(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Override
    public void validateActiveCategory(Long categoryId) {
        categoryService.validateActiveCategory(categoryId);
    }

    @Override
    public long countActiveCategories() {
        return categoryService.countActiveCategories();
    }
}