package com.inventory.category.mapper;

import com.inventory.category.dto.response.CategoryResponse;
import com.inventory.category.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapperImpl implements CategoryMapper {


    @Override
    public CategoryResponse categoryToCategoryResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.isActive(),
                category.getCreatedAt());
    }
}