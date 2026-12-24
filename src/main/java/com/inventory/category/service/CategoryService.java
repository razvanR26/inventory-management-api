package com.inventory.category.service;

import com.inventory.category.dto.request.CategoryCreationRequest;
import com.inventory.category.dto.request.CategoryPatchRequest;
import com.inventory.category.dto.response.CategoryResponse;
import com.inventory.category.entity.Category;
import com.inventory.category.mapper.CategoryMapper;
import com.inventory.category.repository.CategoryRepository;
import com.inventory.common.exception.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(CategoryRepository categoryRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    @Transactional
    public CategoryResponse createCategory(CategoryCreationRequest creationRequest) {
        if(categoryRepository.existsByNameIgnoreCase(creationRequest.name())) {
            throw new EntityAlreadyExistsException("A category with that name already exists");
        }
        Category newCategory = new Category();
        newCategory.setName(creationRequest.name());
        newCategory.setDescription(creationRequest.description());
        Category managedNewCategory = categoryRepository.save(newCategory);

        return categoryMapper.categoryToCategoryResponse(managedNewCategory);
    }

    @Transactional(readOnly = true)
    public CategoryResponse findCategoryById(Long id) {
        return categoryMapper.categoryToCategoryResponse(findCategoryByIdOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Page<CategoryResponse> findCategoriesUsingFilters(int page, int size, boolean active, String name, String sortProperties) {
        if(name == null) {
            name = "";
        } else {
            name = name.strip();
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
        if(!field.equals("id") && !field.equals("name") && !field.equals("createdat")) {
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
        Page<Category> categoryPage = categoryRepository.findCategoryUsingFilters(active, name, pageable);
        return categoryPage.map(categoryMapper::categoryToCategoryResponse);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryPatchRequest categoryPatchRequest) {
        Category categoryToUpdate = findCategoryByIdOrThrow(id);
        if(!categoryPatchRequest.getName().isPresent() && !categoryPatchRequest.getDescription().isPresent()) {
            throw new InvalidRequestException("Cannot send an empty request");
        }
        String nameValue = categoryPatchRequest.getName().getValue();
        String descriptionValue = categoryPatchRequest.getDescription().getValue();
        if(categoryPatchRequest.getName().isPresent()) {
            if(nameValue == null) {
                throw new InvalidRequestException("Name cannot be null");
            } else nameValue = nameValue.strip();
            if(nameValue.isBlank()) {
                throw new InvalidRequestException("Name cannot be empty");
            }
            if(nameValue.length() < 3 || nameValue.length() > 60) {
                throw new InvalidRequestException("Name must be between 3 and 60 characters");
            }
            if(categoryRepository.existsByNameIgnoreCaseAndIdNot(nameValue, id)) {
                throw new EntityAlreadyExistsException("A category with that name already exists");
            }
        }
        if(categoryPatchRequest.getDescription().isPresent()) {
            if(descriptionValue != null) {
                descriptionValue = descriptionValue.strip();
                if(descriptionValue.isBlank()) {
                    throw new InvalidRequestException("Sent description cannot be empty");
                }
                if(descriptionValue.length() > 250) {
                    throw new InvalidRequestException("Description cannot exceed 250 characters");
                }
            }
        }
       if(categoryPatchRequest.getName().isPresent()) {
           categoryToUpdate.setName(nameValue);
       }
       if(categoryPatchRequest.getDescription().isPresent()) {
           categoryToUpdate.setDescription(descriptionValue);
       }
        return categoryMapper.categoryToCategoryResponse(categoryToUpdate);
    }

    @Transactional
    public CategoryResponse activateCategory(Long id) {
        Category updateCategory = findCategoryByIdOrThrow(id);
        if(updateCategory.isActive()) {
            throw new EntityAlreadyActiveException("Cannot activate an already active category");
        }
        updateCategory.activate();
        return categoryMapper.categoryToCategoryResponse(updateCategory);
    }

    @Transactional
    public CategoryResponse deactivateCategory(Long id) {
        Category updateCategory = findCategoryByIdOrThrow(id);
        if(!updateCategory.isActive()) {
            throw new EntityAlreadyDeactivatedException("Cannot deactivate an already deactivated category");
        }
        updateCategory.deactivate();
        return categoryMapper.categoryToCategoryResponse(updateCategory);
    }

    @Transactional(readOnly = true)
    public void validateActiveCategory(Long id) {
        Category existingCategory = findCategoryByIdOrThrow(id);
        if(!existingCategory.isActive()) {
            throw new InvalidRequestException("The category with that id is not active");
        }
    }

    @Transactional(readOnly = true)
    public long countActiveCategories() {
        return categoryRepository.countByActiveTrue();
    }

    private Category findCategoryByIdOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("A category with that id does not exist"));
    }
}