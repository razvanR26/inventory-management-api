package com.inventory.category;

import com.inventory.category.dto.request.CategoryCreationRequest;
import com.inventory.category.dto.request.CategoryPatchRequest;
import com.inventory.category.dto.response.CategoryResponse;
import com.inventory.category.entity.Category;
import com.inventory.category.mapper.CategoryMapper;
import com.inventory.category.repository.CategoryRepository;
import com.inventory.category.service.CategoryService;
import com.inventory.common.PatchField;
import com.inventory.common.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    public void createCategorySuccess() {
        CategoryCreationRequest categoryCreationRequest = new CategoryCreationRequest("test", "testDescription");
        when(categoryRepository.existsByNameIgnoreCase("test")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(categoryMapper.categoryToCategoryResponse(any(Category.class))).thenReturn(new CategoryResponse(1L, "test", "testDescription", true, Instant.now()));
        CategoryResponse categoryResponse = categoryService.createCategory(categoryCreationRequest);
        ArgumentCaptor<Category> capturedCategory = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository, times(1)).save(capturedCategory.capture());
        verify(categoryMapper, times(1)).categoryToCategoryResponse(capturedCategory.getValue());
        assertEquals("test", capturedCategory.getValue().getName());
        assertEquals("testDescription", capturedCategory.getValue().getDescription());
        assertEquals(1L, categoryResponse.id());
        assertEquals("test", categoryResponse.name());
        assertEquals("testDescription", categoryResponse.description());
        assertTrue(categoryResponse.active());
        assertNotNull(categoryResponse.createdAt());
    }

    @Test
    public void createCategoryAlreadyExists() {
        CategoryCreationRequest categoryCreationRequest = new CategoryCreationRequest("test", "testDescription");
        when(categoryRepository.existsByNameIgnoreCase("test")).thenReturn(true);
        assertThrows(EntityAlreadyExistsException.class, () -> categoryService.createCategory(categoryCreationRequest));
        verify(categoryRepository, never()).save(any(Category.class));
        verifyNoInteractions(categoryMapper);
    }

    @Test
    public void findCategoriesUsingFiltersSuccess() {
        int page = 0;
        int size = 10;
        boolean active = true;
        String name = " office ";
        String sortProperties = "name,asc";
        when(categoryRepository.findCategoryUsingFilters(anyBoolean(), anyString(), any())).thenReturn(Page.empty());
        categoryService.findCategoriesUsingFilters(page, size, active, name, sortProperties);
        ArgumentCaptor<Pageable> capturedPageable = ArgumentCaptor.forClass(Pageable.class);
        Sort sort = Sort.by(Sort.Direction.ASC, "name");
        sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        verify(categoryRepository).findCategoryUsingFilters(eq(active), eq("office"), capturedPageable.capture());
        assertEquals(0, capturedPageable.getValue().getPageNumber());
        assertEquals(10, capturedPageable.getValue().getPageSize());
        assertEquals(sort, capturedPageable.getValue().getSort());
    }

    @Test
    public void findCategoriesUsingFiltersInvalidSort() {
        int page = 0;
        int size = 10;
        boolean active = true;
        String name = " office ";
        String sortProperties = "random,asc";
        assertThrows(InvalidSortException.class, () -> categoryService.findCategoriesUsingFilters(page, size, active, name, sortProperties));
        verifyNoInteractions(categoryRepository);
    }

    @Test
    public void updateCategorySuccess() {
        Category category = new Category();
        category.setName("Furniture");
        category.setDescription("Interior decorations");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        CategoryPatchRequest categoryPatchRequest = new CategoryPatchRequest();
        PatchField<String> name = new PatchField<>();
        name.setValue("Furniture Updated");
        categoryPatchRequest.setName(name);
        categoryService.updateCategory(1L, categoryPatchRequest);
        assertEquals(categoryPatchRequest.getName().getValue(), category.getName());
        assertEquals("Interior decorations", category.getDescription());
        verify(categoryMapper).categoryToCategoryResponse(category);
    }

    @Test
    public void updateCategoryEmptyRequest() {
        Category category = new Category();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        CategoryPatchRequest categoryPatchRequest = new CategoryPatchRequest();
        assertThrows(InvalidRequestException.class, () -> categoryService.updateCategory(1L, categoryPatchRequest));
        verifyNoInteractions(categoryMapper);
    }

    @Test
    public void updateCategoryNameAlreadyExists() {
        Category category = new Category();
        category.setName("Furniture");
        category.setDescription("Interior decorations");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Furniture Updated", 1L)).thenReturn(true);
        CategoryPatchRequest categoryPatchRequest = new CategoryPatchRequest();
        PatchField<String> name = new PatchField<>();
        name.setValue("Furniture Updated");
        categoryPatchRequest.setName(name);
        assertThrows(EntityAlreadyExistsException.class, () -> categoryService.updateCategory(1L, categoryPatchRequest));
        assertEquals("Furniture", category.getName());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    public void updateCategoryClearsOptionalField() {
        Category category = new Category();
        category.setName("Furniture");
        category.setDescription("Interior decorations");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        CategoryPatchRequest categoryPatchRequest = new CategoryPatchRequest();
        PatchField<String> description = new PatchField<>();
        description.setValue(null);
        categoryPatchRequest.setDescription(description);
        categoryService.updateCategory(1L, categoryPatchRequest);
        assertEquals("Furniture", category.getName());
        assertNull(category.getDescription());
        verify(categoryMapper).categoryToCategoryResponse(category);
    }

    @Test
    public void activateCategorySuccess() {
        Category category = new Category();
        category.deactivate();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        categoryService.activateCategory(1L);
        assertTrue(category.isActive());
        verify(categoryMapper).categoryToCategoryResponse(category);
    }

    @Test
    public void activateCategoryAlreadyActive() {
        Category category = new Category();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        assertThrows(EntityAlreadyActiveException.class, () -> categoryService.activateCategory(1L));
        verifyNoInteractions(categoryMapper);
    }

    @Test
    public void deactivateCategorySuccess() {
        Category category = new Category();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        categoryService.deactivateCategory(1L);
        assertFalse(category.isActive());
        verify(categoryMapper).categoryToCategoryResponse(category);
    }

    @Test
    public void deactivateCategoryAlreadyDeactivated() {
        Category category = new Category();
        category.deactivate();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        assertThrows(EntityAlreadyDeactivatedException.class, () -> categoryService.deactivateCategory(1L));
        verifyNoInteractions(categoryMapper);
    }

    @Test
    public void validateActiveCategorySuccess() {
        Category category = new Category();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        categoryService.validateActiveCategory(1L);
    }

    @Test
    public void validateActiveCategoryInactive() {
        Category category = new Category();
        category.deactivate();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        assertThrows(InvalidRequestException.class, () -> categoryService.validateActiveCategory(1L));
    }
}