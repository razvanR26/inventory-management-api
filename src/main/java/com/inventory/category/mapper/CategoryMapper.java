package com.inventory.category.mapper;

import com.inventory.category.dto.response.CategoryResponse;
import com.inventory.category.entity.Category;

public interface CategoryMapper {

    CategoryResponse categoryToCategoryResponse(Category category);
}