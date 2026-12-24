package com.inventory.product;

import com.inventory.category.api.CategoryLookup;
import com.inventory.common.PatchField;
import com.inventory.common.exception.*;
import com.inventory.inventory.api.InventoryCreator;
import com.inventory.product.dto.request.ProductActivateRequest;
import com.inventory.product.dto.request.ProductCreateRequest;
import com.inventory.product.dto.request.ProductPatchRequest;
import com.inventory.product.entity.Product;
import com.inventory.product.mapper.ProductMapper;
import com.inventory.product.repository.ProductRepository;
import com.inventory.product.service.InvalidPriceRangeException;
import com.inventory.product.service.ProductService;
import com.inventory.productsupplier.api.ProductSupplierAssociationManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private CategoryLookup categoryLookup;

    @Mock
    private Validator validator;

    @Mock
    private ProductSupplierAssociationManager productSupplierAssociationManager;

    @Mock
    private InventoryCreator inventoryCreator;

    @InjectMocks
    private ProductService productService;

    @Test
    public void productCreationSuccess() {
        ProductCreateRequest productCreateRequest = new ProductCreateRequest("SKU-001", "Chair", "Furniture", BigDecimal.valueOf(100.0),
                5L, 1L, 1L, BigDecimal.valueOf(90.0));
        Product savedProduct = mock(Product.class);
        when(productRepository.existsBySkuIgnoreCase("SKU-001")).thenReturn(false);
        when(savedProduct.getId()).thenReturn(10L);
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);
        productService.createProduct(productCreateRequest);
        ArgumentCaptor<Product> capturedProduct = ArgumentCaptor.forClass(Product.class);
        verify(categoryLookup).validateActiveCategory(productCreateRequest.categoryId());
        verify(inventoryCreator).createInventory(10L);
        verify(productSupplierAssociationManager).createProductSupplier(10L, productCreateRequest.supplierId(), productCreateRequest.purchasePrice());
        verify(productRepository).save(capturedProduct.capture());
        assertEquals("SKU-001", capturedProduct.getValue().getSku());
        assertEquals("Chair", capturedProduct.getValue().getName());
        assertEquals("Furniture", capturedProduct.getValue().getDescription());
        assertEquals(BigDecimal.valueOf(100.0), capturedProduct.getValue().getPrice());
        assertEquals(5L, capturedProduct.getValue().getMinStock());
        assertEquals(1L, capturedProduct.getValue().getCategoryId());
        verify(productMapper).productToProductResponse(savedProduct);
    }

    @Test
    public void productCreationSkuExists() {
        ProductCreateRequest productCreateRequest = new ProductCreateRequest("SKU-001", "Chair", "Furniture", BigDecimal.valueOf(100.0),
                5L, 1L, 1L, BigDecimal.valueOf(90.0));
        when(productRepository.existsBySkuIgnoreCase("SKU-001")).thenReturn(true);
        assertThrows(EntityAlreadyExistsException.class, () -> productService.createProduct(productCreateRequest));
        verifyNoInteractions(categoryLookup);
        verify(productRepository, never()).save(any(Product.class));
        verifyNoInteractions(productSupplierAssociationManager);
        verifyNoInteractions(inventoryCreator);
    }

    @Test
    public void productCreationInvalidSku() {
        ProductCreateRequest productCreateRequest = new ProductCreateRequest("***", "Chair", "Furniture", BigDecimal.valueOf(100.0),
                5L, 1L, 1L, BigDecimal.valueOf(90.0));
        assertThrows(InvalidRequestException.class, () -> productService.createProduct(productCreateRequest));
        verifyNoInteractions(productRepository);
    }

    @Test
    public void productCreationInactiveCategory() {
        ProductCreateRequest productCreateRequest = new ProductCreateRequest("SKU-001", "Chair", "Furniture", BigDecimal.valueOf(100.0),
                5L, 1L, 1L, BigDecimal.valueOf(90.0));
        when(productRepository.existsBySkuIgnoreCase("SKU-001")).thenReturn(false);
        doThrow(InvalidRequestException.class).when(categoryLookup).validateActiveCategory(1L);
        assertThrows(InvalidRequestException.class, () -> productService.createProduct(productCreateRequest));
        verify(categoryLookup).validateActiveCategory(1L);
        verify(productRepository, never()).save(any(Product.class));
        verifyNoInteractions(productSupplierAssociationManager);
        verifyNoInteractions(inventoryCreator);
    }

    @Test
    public void productCreationFailsWhenSupplierAssociationCannotBeCreated() {
        ProductCreateRequest productCreateRequest = new ProductCreateRequest("SKU-001", "Chair", "Furniture", BigDecimal.valueOf(100.0),
                5L, 1L, 1L, BigDecimal.valueOf(90.0));
        Product savedProduct = mock(Product.class);
        when(productRepository.existsBySkuIgnoreCase("SKU-001")).thenReturn(false);
        when(savedProduct.getId()).thenReturn(10L);
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);
        doThrow(InvalidRequestException.class).when(productSupplierAssociationManager).createProductSupplier(10L, 1L, productCreateRequest.purchasePrice());
        assertThrows(InvalidRequestException.class, () -> productService.createProduct(productCreateRequest));
        verify(categoryLookup).validateActiveCategory(productCreateRequest.categoryId());
        verify(productSupplierAssociationManager).createProductSupplier(10L, productCreateRequest.supplierId(), productCreateRequest.purchasePrice());
        verifyNoInteractions(inventoryCreator);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    public void deactivateProductSuccess() {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);
        when(product.isActive()).thenReturn(true);
        when(productRepository.findByIdAndLock(1L)).thenReturn(Optional.of(product));
        productService.deactivateProduct(product.getId());
        verify(product).deactivate();
        verify(productSupplierAssociationManager).closeAllActiveAssociations(product.getId());
    }

    @Test
    public void deactivateProductAlreadyDeactivated() {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);
        when(product.isActive()).thenReturn(false);
        when(productRepository.findByIdAndLock(1L)).thenReturn(Optional.of(product));
        assertThrows(EntityAlreadyDeactivatedException.class, () -> productService.deactivateProduct(product.getId()));
        verify(product, never()).deactivate();
        verifyNoInteractions(productSupplierAssociationManager);
    }

    @Test
    public void activateProductSuccess() {
        ProductActivateRequest productActivateRequest = new ProductActivateRequest(1L, BigDecimal.valueOf(90.0));
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);
        when(product.isActive()).thenReturn(false);
        when(productRepository.findByIdAndLock(1L)).thenReturn(Optional.of(product));
        productService.activateProduct(product.getId(), productActivateRequest);
        verify(product).activate();
        verify(productSupplierAssociationManager).createProductSupplier(product.getId(), productActivateRequest.supplierId(), productActivateRequest.purchasePrice());
    }

    @Test
    public void activateProductAlreadyActive() {
        ProductActivateRequest productActivateRequest = new ProductActivateRequest(1L, BigDecimal.valueOf(90.0));
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(1L);
        when(product.isActive()).thenReturn(true);
        when(productRepository.findByIdAndLock(1L)).thenReturn(Optional.of(product));
        assertThrows(EntityAlreadyActiveException.class, () -> productService.activateProduct(product.getId(), productActivateRequest));
        verify(product, never()).activate();
        verifyNoInteractions(productSupplierAssociationManager);
    }

    @Test
    public void updateProductSuccess() {
        Product product = new Product();
        product.setSku("SKU-001");
        product.setName("Chair");
        product.setPrice(BigDecimal.valueOf(100));
        product.setMinStock(5L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        ProductPatchRequest productPatchRequest = new ProductPatchRequest();
        PatchField<String> name = new PatchField<>();
        name.setValue("Updated Chair");
        productPatchRequest.setName(name);
        PatchField<BigDecimal> price = new PatchField<>();
        price.setValue(BigDecimal.valueOf(200));
        productPatchRequest.setPrice(price);
        when(validator.validateValue(Product.class, "price", productPatchRequest.getPrice().getValue())).thenReturn(Set.of());
        productService.updateProduct(1L, productPatchRequest);
        assertEquals(productPatchRequest.getName().getValue(), product.getName());
        assertEquals(productPatchRequest.getPrice().getValue(), product.getPrice());
        assertEquals(5L, product.getMinStock());
        verifyNoInteractions(categoryLookup);
    }

    @Test
    public void updateProductEmptyRequest() {
        Product product = new Product();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        ProductPatchRequest productPatchRequest = new ProductPatchRequest();
        assertThrows(InvalidRequestException.class, () -> productService.updateProduct(1L, productPatchRequest));
    }

    @Test
    public void updateProductInvalidPrice() {
        Product product = new Product();
        product.setPrice(BigDecimal.valueOf(100));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        ProductPatchRequest productPatchRequest = new ProductPatchRequest();
        PatchField<BigDecimal> price = new PatchField<>();
        price.setValue(BigDecimal.ZERO);
        productPatchRequest.setPrice(price);
        assertThrows(InvalidRequestException.class, () -> productService.updateProduct(1L, productPatchRequest));
        assertEquals(BigDecimal.valueOf(100), product.getPrice());
        verifyNoInteractions(categoryLookup);
        verifyNoInteractions(productMapper);
    }

    @Test
    public void updateProductPriceViolatesDigitsConstraint() {
        Product product = new Product();
        ConstraintViolation<Product> violation = mock(ConstraintViolation.class);
        product.setPrice(BigDecimal.valueOf(100));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        ProductPatchRequest productPatchRequest = new ProductPatchRequest();
        PatchField<BigDecimal> price = new PatchField<>();
        BigDecimal invalidPrice = new BigDecimal("100.001");
        price.setValue(invalidPrice);
        productPatchRequest.setPrice(price);
        when(validator.validateValue(Product.class, "price", invalidPrice)).thenReturn(Set.of(violation));
        assertThrows(InvalidRequestException.class, () -> productService.updateProduct(1L, productPatchRequest));
        assertEquals(BigDecimal.valueOf(100), product.getPrice());
        verifyNoInteractions(categoryLookup);
        verifyNoInteractions(productMapper);
    }

    @Test
    public void updateProductInvalidCategoryId() {
        Product product = new Product();
        product.setCategoryId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        ProductPatchRequest productPatchRequest = new ProductPatchRequest();
        PatchField<Long> categoryId = new PatchField<>();
        Long categoryIdValue = 0L;
        categoryId.setValue(categoryIdValue);
        productPatchRequest.setCategoryId(categoryId);
        assertThrows(InvalidRequestException.class, () -> productService.updateProduct(1L, productPatchRequest));
        assertEquals(1L, product.getCategoryId());
        verifyNoInteractions(categoryLookup);
        verifyNoInteractions(productMapper);
    }

    @Test
    public void findProductUsingFilters() {
        int page = 0;
        int size = 10;
        String sku = " sku-001 ";
        String name = " Chair ";
        boolean active = true;
        BigDecimal minPrice = BigDecimal.valueOf(50);
        BigDecimal maxPrice = BigDecimal.valueOf(100);
        Long categoryId = 1L;
        String sortProperties = "createdAt,desc";
        when(productRepository.findProductsUsingFilters(anyBoolean(), anyString(), anyString(), any(), any(), anyLong(), any())).thenReturn(Page.empty());
        productService.findProductsUsingFilters(page, size, active, sku, name, minPrice, maxPrice, categoryId, sortProperties);
        ArgumentCaptor<Pageable> capturedPageable = ArgumentCaptor.forClass(Pageable.class);
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        verify(productRepository).findProductsUsingFilters(eq(active), eq("SKU-001"), eq("Chair"), eq(minPrice), eq(maxPrice), eq(categoryId), capturedPageable.capture());
        assertEquals(0, capturedPageable.getValue().getPageNumber());
        assertEquals(10, capturedPageable.getValue().getPageSize());
        assertEquals(sort, capturedPageable.getValue().getSort());
    }

    @Test
    public void findProductsInvalidPriceRange() {
        int page = 0;
        int size = 10;
        String sku = " sku-001 ";
        String name = " Chair ";
        boolean active = true;
        BigDecimal minPrice = BigDecimal.valueOf(500);
        BigDecimal maxPrice = BigDecimal.valueOf(100);
        Long categoryId = 1L;
        String sortProperties = "createdAt,desc";
        assertThrows(InvalidPriceRangeException.class, () -> productService.findProductsUsingFilters(page, size, active, sku, name, minPrice, maxPrice, categoryId, sortProperties));
        verifyNoInteractions(productRepository);
    }

    @Test
    public void findProductsInvalidSortField() {
        int page = 0;
        int size = 10;
        String sku = " sku-001 ";
        String name = " Chair ";
        boolean active = true;
        BigDecimal minPrice = BigDecimal.valueOf(50);
        BigDecimal maxPrice = BigDecimal.valueOf(100);
        Long categoryId = 1L;
        String sortProperties = "random,desc";
        assertThrows(InvalidSortException.class, () -> productService.findProductsUsingFilters(page, size, active, sku, name, minPrice, maxPrice, categoryId, sortProperties));
        verifyNoInteractions(productRepository);
    }
}