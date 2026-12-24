package com.inventory.stockmovement;

import com.inventory.common.crypto.Sha256Hasher;
import com.inventory.common.exception.EntityAlreadyExistsException;
import com.inventory.common.exception.InvalidRequestException;
import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.idempotency.api.IdempotencyOperations;
import com.inventory.inventory.api.InventoryLookup;
import com.inventory.inventory.api.InventoryStockOperations;
import com.inventory.inventory.api.StockSnapshot;
import com.inventory.product.api.ProductLock;
import com.inventory.product.api.ProductLockSnapshot;
import com.inventory.product.api.ProductLookup;
import com.inventory.security.identity.CurrentUserProvider;
import com.inventory.stockmovement.dto.request.CorrectionRequest;
import com.inventory.stockmovement.dto.request.StockMovementRequest;
import com.inventory.stockmovement.entity.StockMovement;
import com.inventory.stockmovement.enums.StockMovementType;
import com.inventory.stockmovement.mapper.StockMovementMapper;
import com.inventory.stockmovement.repository.StockMovementRepository;
import com.inventory.stockmovement.service.StockMovementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StockMovementServiceTest {

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private StockMovementMapper stockMovementMapper;

    @Mock
    private InventoryStockOperations inventoryStockOperations;

    @Mock
    private ProductLookup productLookup;

    @Mock
    private ProductLock productLock;

    @Mock
    private InventoryLookup inventoryLookup;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private Sha256Hasher hasher;

    @Mock
    private IdempotencyOperations idempotencyOperations;

    @Spy
    private ObjectMapper objectMapper = JsonMapper.builder()
            .findAndAddModules()
            .build();

    @InjectMocks
    private StockMovementService stockMovementService;

    private static final String testHash = "test-hash";
    private final String testKey = "test-key";

    public void setUpIdempotency() {
        when(currentUserProvider.getCurrentUserSubject()).thenReturn(testHash);
        when(hasher.hash(anyString())).thenReturn(testHash);
        when(idempotencyOperations.start(testHash, testHash, testHash)).thenReturn(Optional.empty());
    }

    @Test
    public void stockOutActionCannotMakeInventoryQuantityNegative() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_OUT, 15L, "Stock update");
        when(productLookup.productExists(stockMovementRequest.productId())).thenReturn(true);
        when(inventoryStockOperations.getStockSnapshot(stockMovementRequest.productId())).thenReturn(new StockSnapshot(100L, 10L, 3L));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verify(inventoryStockOperations, never()).updateQuantity(anyLong(), anyLong(), anyLong());
    }

    @Test
    public void inactiveProductCannotReceiveAStockInAction() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_IN, 15L, "Stock update");
        when(productLookup.productExists(stockMovementRequest.productId())).thenReturn(true);
        when(productLock.lockProductForUpdate(stockMovementRequest.productId())).thenReturn(new ProductLockSnapshot(false));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verify(inventoryStockOperations, never()).getStockSnapshot(anyLong());
    }

    @Test
    public void cannotExceedMaxStockLimit() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_IN, 10L, "Stock update");
        when(productLookup.productExists(stockMovementRequest.productId())).thenReturn(true);
        when(productLock.lockProductForUpdate(stockMovementRequest.productId())).thenReturn(new ProductLockSnapshot(true));
        when(inventoryStockOperations.getStockSnapshot(stockMovementRequest.productId())).thenReturn(new StockSnapshot(1L, 999_995L, 1L));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verify(inventoryStockOperations, never()).updateQuantity(anyLong(), anyLong(), anyLong());
    }

    @Test
    public void stockUpperLimitReached() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_IN, 10L, "Stock update");
        when(productLookup.productExists(stockMovementRequest.productId())).thenReturn(true);
        when(productLock.lockProductForUpdate(stockMovementRequest.productId())).thenReturn(new ProductLockSnapshot(true));
        when(inventoryStockOperations.getStockSnapshot(stockMovementRequest.productId())).thenReturn(new StockSnapshot(1L, 999_990L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 1_000_000L, 1L)).thenReturn(new StockSnapshot(1L, 1_000_000L, 2L));
        stockMovementService.createStockMovement(stockMovementRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 1_000_000L, 1L);
    }

    @Test
    public void stockOutCanReduceInventoryQuantityToZero() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_OUT, 10L, "Stock update");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 0L, 1L)).thenReturn(new StockSnapshot(1L, 0L, 2L));
        stockMovementService.createStockMovement(stockMovementRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 0L, 1L);
    }

    @Test
    public void stockOutActionCannotHaveZeroQuantity() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_OUT, 0L, "Stock update");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verify(inventoryStockOperations, never()).updateQuantity(anyLong(), anyLong(), anyLong());
    }

    @Test
    public void stockInActionCannotHaveZeroQuantity() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_IN, 0L, "Stock update");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(productLock.lockProductForUpdate(1L)).thenReturn(new ProductLockSnapshot(true));
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verify(inventoryStockOperations, never()).updateQuantity(anyLong(), anyLong(), anyLong());
    }

    @Test
    public void adjustmentCannotBeCreatedIfNewQuantityIsTheSame() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.ADJUSTMENT, 10L, "Stock adjust");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verify(inventoryStockOperations, never()).updateQuantity(anyLong(), anyLong(), anyLong());
    }

    @Test
    public void validAdjustmentAction() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.ADJUSTMENT, 15L, "Stock adjust");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 15L, 1L)).thenReturn(new StockSnapshot(1L, 15L, 2L));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        stockMovementService.createStockMovement(stockMovementRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 15L, 1L);
        ArgumentCaptor<StockMovement> capturedStockMovement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(capturedStockMovement.capture());
        assertEquals(10L, capturedStockMovement.getValue().getQuantityBefore());
        assertEquals(15L, capturedStockMovement.getValue().getQuantityAfter());
        assertEquals(5L, capturedStockMovement.getValue().getQuantityChanged());
    }

    @Test
    public void validStockOutAction() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_OUT, 4L, "Stock update");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 6L, 1L)).thenReturn(new StockSnapshot(1L, 6L, 2L));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        stockMovementService.createStockMovement(stockMovementRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 6L, 1L);
        ArgumentCaptor<StockMovement> capturedStockMovement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(capturedStockMovement.capture());
        assertEquals(10L, capturedStockMovement.getValue().getQuantityBefore());
        assertEquals(6L, capturedStockMovement.getValue().getQuantityAfter());
        assertEquals(-4L, capturedStockMovement.getValue().getQuantityChanged());
    }

    @Test
    public void validStockInAction() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_IN, 5L, "Stock update");
        when(productLookup.productExists(1L)).thenReturn(true);
        when(productLock.lockProductForUpdate(1L)).thenReturn(new ProductLockSnapshot(true));
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 15L, 1L)).thenReturn(new StockSnapshot(1L, 15L, 2L));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        stockMovementService.createStockMovement(stockMovementRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 15L, 1L);
        ArgumentCaptor<StockMovement> capturedStockMovement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(capturedStockMovement.capture());
        assertEquals(10L, capturedStockMovement.getValue().getQuantityBefore());
        assertEquals(15L, capturedStockMovement.getValue().getQuantityAfter());
        assertEquals(5L, capturedStockMovement.getValue().getQuantityChanged());
    }

    @Test
    public void stockMovementCannotBeCreatedForNonexistentProduct() {
        setUpIdempotency();
        StockMovementRequest stockMovementRequest = new StockMovementRequest(1L, StockMovementType.STOCK_OUT, 5L, "Stock update");
        when(productLookup.productExists(1L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> stockMovementService.createStockMovement(stockMovementRequest, testKey));
        verifyNoInteractions(inventoryStockOperations);
    }

    @Test
    public void alreadyCorrectedMovementCannotBeCorrected() {
        setUpIdempotency();
        CorrectionRequest correctionRequest = new CorrectionRequest(10L, "Real stock");
        StockMovement stockMovement = new StockMovement();
        when(stockMovementRepository.findById(1L)).thenReturn(Optional.of(stockMovement));
        when(stockMovementRepository.existsByCorrectionOfId(1L)).thenReturn(true);
        assertThrows(EntityAlreadyExistsException.class, () -> stockMovementService.correctStockMovement(1L, correctionRequest, testKey));
        verifyNoInteractions(inventoryStockOperations);
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    public void correctionMovementCannotSetNewQuantityTheSameAsTheOld() {
        setUpIdempotency();
        CorrectionRequest correctionRequest = new CorrectionRequest(10L, "Real stock");
        StockMovement stockMovement = new StockMovement(1L, 1L , StockMovementType.STOCK_OUT, 15L , 10L, 5L,
                "test", "test", null);
        when(stockMovementRepository.findById(1L)).thenReturn(Optional.of(stockMovement));
        when(stockMovementRepository.existsByCorrectionOfId(1L)).thenReturn(false);
        when(inventoryLookup.findProductIdByInventoryId(1L)).thenReturn(1L);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        assertThrows(InvalidRequestException.class, () -> stockMovementService.correctStockMovement(1L, correctionRequest, testKey));
        verify(inventoryStockOperations, never()).updateQuantity(anyLong(), anyLong(), anyLong());
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    public void validCorrection() {
        setUpIdempotency();
        CorrectionRequest correctionRequest = new CorrectionRequest(15L, "Real stock");
        StockMovement stockMovement = mock(StockMovement.class);
        when(stockMovement.getId()).thenReturn(1L);
        when(stockMovement.getInventoryId()).thenReturn(1L);
        when(stockMovementRepository.findById(1L)).thenReturn(Optional.of(stockMovement));
        when(stockMovementRepository.existsByCorrectionOfId(1L)).thenReturn(false);
        when(inventoryLookup.findProductIdByInventoryId(1L)).thenReturn(1L);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 15L, 1L)).thenReturn(new StockSnapshot(1L, 15L, 2L));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        stockMovementService.correctStockMovement(1L, correctionRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 15L, 1L);
        ArgumentCaptor<StockMovement> capturedStockMovement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(capturedStockMovement.capture());
        assertEquals(StockMovementType.ADJUSTMENT, capturedStockMovement.getValue().getStockMovementType());
        assertEquals(1L, capturedStockMovement.getValue().getCorrectionOfId());
        assertEquals(10L, capturedStockMovement.getValue().getQuantityBefore());
        assertEquals(15L, capturedStockMovement.getValue().getQuantityAfter());
        assertEquals(5L, capturedStockMovement.getValue().getQuantityChanged());
    }

    @Test
    public void inexistentStockMovementForCorrection() {
        setUpIdempotency();
        CorrectionRequest correctionRequest = new CorrectionRequest(15L, "Real stock");
        when(stockMovementRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> stockMovementService.correctStockMovement(1L, correctionRequest, testKey));
        verifyNoInteractions(inventoryLookup);
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    public void zeroStockAfterCorrection() {
        setUpIdempotency();
        CorrectionRequest correctionRequest = new CorrectionRequest(0L, "Real stock");
        StockMovement stockMovement = mock(StockMovement.class);
        when(stockMovement.getId()).thenReturn(1L);
        when(stockMovement.getInventoryId()).thenReturn(1L);
        when(stockMovementRepository.findById(1L)).thenReturn(Optional.of(stockMovement));
        when(stockMovementRepository.existsByCorrectionOfId(1L)).thenReturn(false);
        when(inventoryLookup.findProductIdByInventoryId(1L)).thenReturn(1L);
        when(inventoryStockOperations.getStockSnapshot(1L)).thenReturn(new StockSnapshot(1L, 10L, 1L));
        when(inventoryStockOperations.updateQuantity(1L, 0L, 1L)).thenReturn(new StockSnapshot(1L, 0L, 2L));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        stockMovementService.correctStockMovement(1L, correctionRequest, testKey);
        verify(inventoryStockOperations).updateQuantity(1L, 0L, 1L);
        ArgumentCaptor<StockMovement> capturedStockMovement = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(capturedStockMovement.capture());
        assertEquals(StockMovementType.ADJUSTMENT, capturedStockMovement.getValue().getStockMovementType());
        assertEquals(1L, capturedStockMovement.getValue().getCorrectionOfId());
        assertEquals(10L, capturedStockMovement.getValue().getQuantityBefore());
        assertEquals(0L, capturedStockMovement.getValue().getQuantityAfter());
        assertEquals(-10L, capturedStockMovement.getValue().getQuantityChanged());
    }

    @Test
    public void findStockMovementUsingFiltersSuccess() {
        int page = 0;
        int size = 10;
        Long productId = 10L;
        Long inventoryId = 1L;
        StockMovementType stockMovementType  = StockMovementType.STOCK_IN;
        Instant fromDate = Instant.now();
        Instant toDate = Instant.now().plus(Duration.ofMinutes(5));
        String sortProperties = "createdAt,asc";
        when(inventoryLookup.findInventoryIdByProductId(productId)).thenReturn(inventoryId);
        when(hasher.hash("test-sub")).thenReturn("hashed-test-sub");
        when(stockMovementRepository.findStockMovementUsingFilters(anyLong(), any(), anyString(), any(), any(), any())).thenReturn(Page.empty());
        stockMovementService.findStockMovementUsingFilters(page, size, productId, stockMovementType, "test-sub", fromDate, toDate, sortProperties);
        ArgumentCaptor<Pageable> capturedPageable = ArgumentCaptor.forClass(Pageable.class);
        Sort sort = Sort.by(Sort.Direction.ASC, "createdAt");
        sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        verify(stockMovementRepository).findStockMovementUsingFilters(eq(inventoryId), eq(stockMovementType), eq("hashed-test-sub"), eq(fromDate), eq(toDate), capturedPageable.capture());
        assertEquals(0, capturedPageable.getValue().getPageNumber());
        assertEquals(10, capturedPageable.getValue().getPageSize());
        assertEquals(sort, capturedPageable.getValue().getSort());
    }

    @Test
    public void findStockMovementUsingFiltersInvalidDateRange() {
        int page = 0;
        int size = 10;
        Long productId = 10L;
        Long inventoryId = 1L;
        when(inventoryLookup.findInventoryIdByProductId(productId)).thenReturn(inventoryId);
        StockMovementType stockMovementType  = StockMovementType.STOCK_IN;
        String sortProperties = "createdAt,asc";
        Instant fromDate = Instant.now().plus(Duration.ofMinutes(5));
        Instant toDate = Instant.now();
        assertThrows(InvalidRequestException.class, () -> stockMovementService.findStockMovementUsingFilters(page, size, productId, stockMovementType, null, fromDate, toDate, sortProperties));
        verifyNoInteractions(stockMovementRepository);
    }
}