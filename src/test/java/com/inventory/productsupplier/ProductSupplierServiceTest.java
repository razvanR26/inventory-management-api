package com.inventory.productsupplier;

import com.inventory.common.exception.*;
import com.inventory.product.api.ProductLock;
import com.inventory.product.api.ProductLockSnapshot;
import com.inventory.product.api.ProductLookup;
import com.inventory.productsupplier.entity.ProductSupplier;
import com.inventory.productsupplier.mapper.ProductSupplierMapper;
import com.inventory.productsupplier.repository.ProductSupplierRepository;
import com.inventory.productsupplier.service.ProductSupplierService;
import com.inventory.supplier.api.SupplierLock;
import com.inventory.supplier.api.SupplierLockSnapshot;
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
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductSupplierServiceTest {

    @Mock
    private ProductSupplierRepository productSupplierRepository;

    @Mock
    private ProductSupplierMapper productSupplierMapper;

    @Mock
    private ProductLock productLock;

    @Mock
    private SupplierLock supplierLock;

    @Mock
    private ProductLookup productLookup;

    @InjectMocks
    private ProductSupplierService productSupplierService;

    @Test
    public void createProductSupplierAssociationSuccess() {
        when(productLock.lockProductForUpdate(1L)).thenReturn(new ProductLockSnapshot(true));
        when(supplierLock.lockSupplierForUpdate(2L)).thenReturn(new SupplierLockSnapshot(true));
        when(productSupplierRepository.existsByProductIdAndSupplierIdAndActiveTrue(1L, 2L)).thenReturn(false);
        when(productSupplierRepository.save(any(ProductSupplier.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ProductSupplier> capturedProductSupplier = ArgumentCaptor.forClass(ProductSupplier.class);
        productSupplierService.createProductSupplierAssociation(1L, 2L, BigDecimal.valueOf(100));
        verify(productSupplierRepository).save(capturedProductSupplier.capture());
        verify(productSupplierMapper).productSupplierToProductSupplierResponse(any(ProductSupplier.class));
        assertEquals(1L, capturedProductSupplier.getValue().getProductId());
        assertEquals(2L, capturedProductSupplier.getValue().getSupplierId());
        assertEquals(BigDecimal.valueOf(100), capturedProductSupplier.getValue().getPurchasePrice());
        assertTrue(capturedProductSupplier.getValue().isActive());
    }

    @Test
    public void createProductSupplierAssociationInactiveProduct() {
        when(productLock.lockProductForUpdate(1L)).thenReturn(new ProductLockSnapshot(false));
        when(supplierLock.lockSupplierForUpdate(2L)).thenReturn(new SupplierLockSnapshot(true));
        assertThrows(InvalidRequestException.class, () -> productSupplierService.createProductSupplierAssociation(1L, 2L, BigDecimal.valueOf(100)));
        verifyNoInteractions(productSupplierRepository);
        verifyNoInteractions(productSupplierMapper);
    }

    @Test
    public void createProductSupplierAssociationInactiveSupplier() {
        when(productLock.lockProductForUpdate(1L)).thenReturn(new ProductLockSnapshot(true));
        when(supplierLock.lockSupplierForUpdate(2L)).thenReturn(new SupplierLockSnapshot(false));
        assertThrows(InvalidRequestException.class, () -> productSupplierService.createProductSupplierAssociation(1L, 2L, BigDecimal.valueOf(100)));
        verifyNoInteractions(productSupplierRepository);
        verifyNoInteractions(productSupplierMapper);
    }

    @Test
    public void createProductSupplierAssociationAlreadyExists() {
        when(productLock.lockProductForUpdate(1L)).thenReturn(new ProductLockSnapshot(true));
        when(supplierLock.lockSupplierForUpdate(2L)).thenReturn(new SupplierLockSnapshot(true));
        when(productSupplierRepository.existsByProductIdAndSupplierIdAndActiveTrue(1L, 2L)).thenReturn(true);
        assertThrows(EntityAlreadyExistsException.class, () -> productSupplierService.createProductSupplierAssociation(1L, 2L, BigDecimal.valueOf(100)));
        verify(productSupplierRepository, never()).save(any(ProductSupplier.class));
        verifyNoInteractions(productSupplierMapper);
    }

    @Test
    public void closeProductSupplierAssociationSuccess() {
        ProductSupplier productSupplier = mock(ProductSupplier.class);
        when(productSupplierRepository.findByIdAndProductId(1L, 2L)).thenReturn(Optional.of(productSupplier));
        when(productSupplier.isActive()).thenReturn(true);
        when(productSupplierRepository.countByProductIdAndActiveTrue(2L)).thenReturn(2L);
        productSupplierService.closeProductSupplierAssociation(1L, 2L);
        verify(productLock).lockProductForUpdate(2L);
        verify(productSupplier).close(any(Instant.class));
        verify(productSupplierMapper).productSupplierToProductSupplierResponse(productSupplier);
    }

    @Test
    public void closeProductSupplierAssociationOnlyOneAssociationActive() {
        ProductSupplier productSupplier = mock(ProductSupplier.class);
        when(productSupplierRepository.findByIdAndProductId(1L, 2L)).thenReturn(Optional.of(productSupplier));
        when(productSupplier.isActive()).thenReturn(true);
        when(productSupplierRepository.countByProductIdAndActiveTrue(2L)).thenReturn(1L);
        assertThrows(InvalidRequestException.class, () -> productSupplierService.closeProductSupplierAssociation(1L, 2L));
        verify(productSupplier, never()).close(any(Instant.class));
        verifyNoInteractions(productSupplierMapper);
    }

    @Test
    public void closeProductSupplierAssociationAlreadyClosed() {
        ProductSupplier productSupplier = mock(ProductSupplier.class);
        when(productSupplierRepository.findByIdAndProductId(1L, 2L)).thenReturn(Optional.of(productSupplier));
        when(productSupplier.isActive()).thenReturn(false);
        assertThrows(EntityAlreadyDeactivatedException.class, () -> productSupplierService.closeProductSupplierAssociation(1L, 2L));
        verify(productSupplier, never()).close(any(Instant.class));
        verify(productSupplierRepository, never()).countByProductIdAndActiveTrue(anyLong());
        verifyNoInteractions(productSupplierMapper);
    }

    @Test
    public void closeProductSupplierAssociationNotFound() {
        when(productSupplierRepository.findByIdAndProductId(1L, 2L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> productSupplierService.closeProductSupplierAssociation(1L, 2L));
        verify(productSupplierRepository, never()).countByProductIdAndActiveTrue(anyLong());
        verifyNoInteractions(productSupplierMapper);
    }

    @Test
    public void closeAllProductSupplierAssociationsSuccess() {
        ProductSupplier productSupplier = mock(ProductSupplier.class);
        ProductSupplier productSupplier1 = mock(ProductSupplier.class);
        when(productSupplierRepository.findAllByProductIdAndActiveTrue(1L)).thenReturn(List.of(productSupplier, productSupplier1));
        productSupplierService.closeAllProductSupplierAssociations(1L);
        ArgumentCaptor<Instant> capturedInstant = ArgumentCaptor.forClass(Instant.class);
        verify(productLock).lockProductForUpdate(1L);
        verify(productSupplier).close(capturedInstant.capture());
        verify(productSupplier1).close(capturedInstant.getValue());
    }

    @Test
    public void findProductSupplierUsingFilters() {
        int page = 0;
        int size = 10;
        boolean active = true;
        Long supplierId = 2L;
        String sortProperties = "supplierId,desc";
        when(productLookup.productExists(1L)).thenReturn(true);
        when(productSupplierRepository.findProductSuppliersUsingFilters(anyLong(), anyBoolean(), anyLong(), any())).thenReturn(Page.empty());
        productSupplierService.findProductSuppliersUsingFilters(1L, page, size, active, supplierId, sortProperties);
        ArgumentCaptor<Pageable> capturedPageable = ArgumentCaptor.forClass(Pageable.class);
        Sort sort = Sort.by(Sort.Direction.DESC, "supplierId");
        sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        verify(productSupplierRepository).findProductSuppliersUsingFilters(eq(1L), eq(active), eq(supplierId), capturedPageable.capture());
        assertEquals(0, capturedPageable.getValue().getPageNumber());
        assertEquals(10, capturedPageable.getValue().getPageSize());
        assertEquals(sort, capturedPageable.getValue().getSort());
    }

    @Test
    public void findProductSupplierUsingFiltersProductDoesNotExist() {
        int page = 0;
        int size = 10;
        boolean active = true;
        Long supplierId = 2L;
        String sortProperties = "supplierId,desc";
        when(productLookup.productExists(1L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> productSupplierService.findProductSuppliersUsingFilters(1L, page, size, active, supplierId, sortProperties));
        verifyNoInteractions(productSupplierRepository);
    }

    @Test
    public void findProductSupplierUsingFiltersInvalidSortField() {
        int page = 0;
        int size = 10;
        boolean active = true;
        Long supplierId = 2L;
        String sortProperties = "random,desc";
        when(productLookup.productExists(1L)).thenReturn(true);
        assertThrows(InvalidSortException.class, () -> productSupplierService.findProductSuppliersUsingFilters(1L, page, size, active, supplierId, sortProperties));
        verifyNoInteractions(productSupplierRepository);
    }
}