package com.inventory.supplier;

import com.inventory.common.PatchField;
import com.inventory.common.exception.*;
import com.inventory.productsupplier.api.ProductSupplierAssociationManager;
import com.inventory.supplier.dto.request.SupplierCreationRequest;
import com.inventory.supplier.dto.request.SupplierPatchRequest;
import com.inventory.supplier.entity.Supplier;
import com.inventory.supplier.mapper.SupplierMapper;
import com.inventory.supplier.repository.SupplierRepository;
import com.inventory.supplier.service.SupplierService;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SupplierServiceTest {

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private SupplierMapper supplierMapper;

    @Mock
    private Validator validator;

    @Mock
    private ProductSupplierAssociationManager productSupplierAssociationManager;

    @InjectMocks
    private SupplierService supplierService;

    @Test
    public void createSupplierSuccess() {
        SupplierCreationRequest supplierCreationRequest = new SupplierCreationRequest("Furniture Company", "test@test.test", null, null);
        when(supplierRepository.existsByNameIgnoreCase("Furniture Company")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(invocation -> invocation.getArgument(0));
        supplierService.createSupplier(supplierCreationRequest);
        ArgumentCaptor<Supplier> capturedSupplier = ArgumentCaptor.forClass(Supplier.class);
        verify(supplierRepository).save(capturedSupplier.capture());
        verify(supplierMapper).supplierToSupplierResponse(capturedSupplier.getValue());
        assertEquals("Furniture Company", capturedSupplier.getValue().getName());
        assertEquals("test@test.test", capturedSupplier.getValue().getEmail());
    }

    @Test
    public void createSupplierAlreadyExists() {
        SupplierCreationRequest supplierCreationRequest = new SupplierCreationRequest("Furniture Company", "test@test.test", null, null);
        when(supplierRepository.existsByNameIgnoreCase("Furniture Company")).thenReturn(true);
        assertThrows(EntityAlreadyExistsException.class, () -> supplierService.createSupplier(supplierCreationRequest));
        verify(supplierRepository, never()).save(any(Supplier.class));
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void createSupplierInvalidTelephone() {
        SupplierCreationRequest supplierCreationRequest = new SupplierCreationRequest("Furniture Company", "test@test.test", null, "12345");
        when(supplierRepository.existsByNameIgnoreCase("Furniture Company")).thenReturn(false);
        assertThrows(InvalidRequestException.class, () -> supplierService.createSupplier(supplierCreationRequest));
        verify(supplierRepository, never()).save(any(Supplier.class));
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void findSuppliersUsingFiltersSuccess() {
        int page = 0;
        int size = 10;
        boolean active = true;
        String name = " office ";
        String email = " test@test.test ";
        String sortProperties = "name,asc";
        when(supplierRepository.findSupplierUsingFilters(anyBoolean(), anyString(), anyString(), any())).thenReturn(Page.empty());
        supplierService.findSuppliersUsingFilters(page, size, active, name, email, sortProperties);
        ArgumentCaptor<Pageable> capturedPageable = ArgumentCaptor.forClass(Pageable.class);
        Sort sort = Sort.by(Sort.Direction.ASC, "name");
        sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        verify(supplierRepository).findSupplierUsingFilters(eq(active), eq("office"), eq("test@test.test"), capturedPageable.capture());
        assertEquals(0, capturedPageable.getValue().getPageNumber());
        assertEquals(10, capturedPageable.getValue().getPageSize());
        assertEquals(sort, capturedPageable.getValue().getSort());
    }

    @Test
    public void findSuppliersUsingFiltersInvalidSort() {
        int page = 0;
        int size = 10;
        boolean active = true;
        String name = " office ";
        String sortProperties = "random,asc";
        assertThrows(InvalidSortException.class, () -> supplierService.findSuppliersUsingFilters(page, size, active, name, null, sortProperties));
        verifyNoInteractions(supplierRepository);
    }

    @Test
    public void updateSupplierSuccess() {
        Supplier supplier = new Supplier();
        supplier.setName("Furniture Company");
        supplier.setEmail("test@test.test");
        supplier.setTelephone("+12025550173");
        supplier.setAddress("Test Street");
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        SupplierPatchRequest supplierPatchRequest = new SupplierPatchRequest();
        PatchField<String> name = new PatchField<>();
        name.setValue("Furniture Company Updated");
        supplierPatchRequest.setName(name);
        supplierService.updateSupplier(1L, supplierPatchRequest);
        assertEquals(supplierPatchRequest.getName().getValue(), supplier.getName());
        assertEquals("test@test.test", supplier.getEmail());
        assertEquals("+12025550173", supplier.getTelephone());
        assertEquals("Test Street", supplier.getAddress());
        verify(supplierMapper).supplierToSupplierResponse(supplier);
    }

    @Test
    public void updateSupplierEmptyRequest() {
        Supplier supplier = new Supplier();
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        SupplierPatchRequest supplierPatchRequest = new SupplierPatchRequest();
        assertThrows(InvalidRequestException.class, () -> supplierService.updateSupplier(1L, supplierPatchRequest));
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void updateSupplierNameAlreadyExists() {
        Supplier supplier = new Supplier();
        supplier.setName("Furniture Company");
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        when(supplierRepository.existsByNameIgnoreCaseAndIdNot("Furniture Company Updated", 1L)).thenReturn(true);
        SupplierPatchRequest supplierPatchRequest = new SupplierPatchRequest();
        PatchField<String> name = new PatchField<>();
        name.setValue("Furniture Company Updated");
        supplierPatchRequest.setName(name);
        assertThrows(EntityAlreadyExistsException.class, () -> supplierService.updateSupplier(1L, supplierPatchRequest));
        assertEquals("Furniture Company", supplier.getName());
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void updateSupplierClearsOptionalField() {
        Supplier supplier = new Supplier();
        supplier.setName("Furniture Company");
        supplier.setEmail("test@test.test");
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        SupplierPatchRequest supplierPatchRequest = new SupplierPatchRequest();
        PatchField<String> email = new PatchField<>();
        email.setValue(null);
        supplierPatchRequest.setEmail(email);
        supplierService.updateSupplier(1L, supplierPatchRequest);
        assertEquals("Furniture Company", supplier.getName());
        assertNull(supplier.getEmail());
        verify(supplierMapper).supplierToSupplierResponse(supplier);
    }

    @Test
    public void updateSupplierInvalidEmail() {
        Supplier supplier = new Supplier();
        ConstraintViolation<Supplier> violation = mock(ConstraintViolation.class);
        supplier.setName("Furniture Company");
        supplier.setEmail("test@test.test");
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        SupplierPatchRequest supplierPatchRequest = new SupplierPatchRequest();
        when(validator.validateValue(Supplier.class, "email", "test_32232test")).thenReturn(Set.of(violation));
        PatchField<String> email = new PatchField<>();
        email.setValue("test_32232test");
        supplierPatchRequest.setEmail(email);
        assertThrows(InvalidRequestException.class, () -> supplierService.updateSupplier(1L, supplierPatchRequest));
        assertEquals("Furniture Company", supplier.getName());
        assertEquals("test@test.test", supplier.getEmail());
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void activateSupplierSuccess() {
        Supplier supplier = new Supplier();
        supplier.deactivate();
        when(supplierRepository.findByIdAndLock(1L)).thenReturn(Optional.of(supplier));
        supplierService.activateSupplier(1L);
        assertTrue(supplier.isActive());
        verify(supplierMapper).supplierToSupplierResponse(supplier);
    }

    @Test
    public void activateSupplierAlreadyActive() {
        Supplier supplier = new Supplier();
        when(supplierRepository.findByIdAndLock(1L)).thenReturn(Optional.of(supplier));
        assertThrows(EntityAlreadyActiveException.class, () -> supplierService.activateSupplier(1L));
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void deactivateSupplierSuccess() {
        Supplier supplier = new Supplier();
        ReflectionTestUtils.setField(supplier, "id", 1L);
        when(supplierRepository.findByIdAndLock(1L)).thenReturn(Optional.of(supplier));
        when(productSupplierAssociationManager.existsActiveAssociationsForSupplier(1L)).thenReturn(false);
        supplierService.deactivateSupplier(1L);
        assertFalse(supplier.isActive());
        verify(productSupplierAssociationManager).existsActiveAssociationsForSupplier(1L);
        verify(supplierMapper).supplierToSupplierResponse(supplier);
    }

    @Test
    public void deactivateSupplierAlreadyDeactivated() {
        Supplier supplier = new Supplier();
        supplier.deactivate();
        when(supplierRepository.findByIdAndLock(1L)).thenReturn(Optional.of(supplier));
        assertThrows(EntityAlreadyDeactivatedException.class, () -> supplierService.deactivateSupplier(1L));
        verifyNoInteractions(supplierMapper);
    }

    @Test
    public void deactivateSupplierActiveProductSupplierAssociations() {
        Supplier supplier = new Supplier();
        ReflectionTestUtils.setField(supplier, "id", 1L);
        when(supplierRepository.findByIdAndLock(1L)).thenReturn(Optional.of(supplier));
        when(productSupplierAssociationManager.existsActiveAssociationsForSupplier(1L)).thenReturn(true);
        assertThrows(InvalidRequestException.class, () -> supplierService.deactivateSupplier(1L));
        verify(productSupplierAssociationManager).existsActiveAssociationsForSupplier(1L);
        assertTrue(supplier.isActive());
        verifyNoInteractions(supplierMapper);
    }
}