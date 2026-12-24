package com.inventory.stockmovement.service;

import com.inventory.common.exception.EntityAlreadyExistsException;
import com.inventory.common.exception.InvalidRequestException;
import com.inventory.common.exception.InvalidSortException;
import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.idempotency.api.IdempotencyOperations;
import com.inventory.idempotency.api.IdempotencyResponse;
import com.inventory.inventory.api.InventoryLookup;
import com.inventory.inventory.api.InventoryStockOperations;
import com.inventory.inventory.api.StockSnapshot;
import com.inventory.product.api.ProductLock;
import com.inventory.product.api.ProductLockSnapshot;
import com.inventory.product.api.ProductLookup;
import com.inventory.security.identity.CurrentUserProvider;
import com.inventory.common.crypto.Sha256Hasher;
import com.inventory.stockmovement.dto.request.CorrectionRequest;
import com.inventory.stockmovement.dto.request.StockMovementRequest;
import com.inventory.stockmovement.dto.response.StockMovementResponse;
import com.inventory.stockmovement.entity.StockMovement;
import com.inventory.stockmovement.enums.StockMovementType;
import com.inventory.stockmovement.mapper.StockMovementMapper;
import com.inventory.stockmovement.repository.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final StockMovementMapper stockMovementMapper;
    private final InventoryStockOperations inventoryStockOperations;
    private final ProductLookup productLookup;
    private final ProductLock productLock;
    private final InventoryLookup inventoryLookup;
    private final CurrentUserProvider currentUserProvider;
    private final Sha256Hasher hasher;
    private final IdempotencyOperations idempotencyOperations;
    private final ObjectMapper objectMapper;

    public StockMovementService(StockMovementRepository stockMovementRepository, StockMovementMapper stockMovementMapper, InventoryStockOperations inventoryStockOperations,
                                ProductLookup productLookup, ProductLock productLock, InventoryLookup inventoryLookup, CurrentUserProvider currentUserProvider, Sha256Hasher hasher,
                                IdempotencyOperations idempotencyOperations, ObjectMapper objectMapper) {
        this.stockMovementRepository = stockMovementRepository;
        this.stockMovementMapper = stockMovementMapper;
        this.inventoryStockOperations = inventoryStockOperations;
        this.productLookup = productLookup;
        this.productLock = productLock;
        this.inventoryLookup = inventoryLookup;
        this.currentUserProvider = currentUserProvider;
        this.hasher = hasher;
        this.idempotencyOperations = idempotencyOperations;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public StockMovementResponse createStockMovement(StockMovementRequest stockMovementRequest, String idempotencyKey) {
        String currentUserSubject = currentUserProvider.getCurrentUserSubject();
        String userSubHash = hasher.hash(currentUserSubject);
        if(idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidRequestException("IdempotencyKey header cannot be null or blank");
        }
        if(idempotencyKey.length() > 255) {
            throw new InvalidRequestException("IdempotencyKey header cannot exceed 255 characters");
        }
        String idempotencyKeyHash = hasher.hash(idempotencyKey);
        ObjectNode requestNode = objectMapper.createObjectNode();
        requestNode.put("productId", stockMovementRequest.productId());
        requestNode.put("type", stockMovementRequest.type().name());
        requestNode.put("quantity", stockMovementRequest.quantity());
        requestNode.put("reason", stockMovementRequest.reason());
        String requestHash = hasher.hash(requestNode.toString());
        Optional<IdempotencyResponse> existingResponse = idempotencyOperations.start(userSubHash, idempotencyKeyHash, requestHash);
        if(existingResponse.isPresent()) {
            IdempotencyResponse idempotencyResponse = existingResponse.get();
            JsonNode responseBody = idempotencyResponse.responseBody();
            return objectMapper.convertValue(responseBody, StockMovementResponse.class);
        }
        if(!productLookup.productExists(stockMovementRequest.productId())) {
            throw new ResourceNotFoundException("A product with that id does not exist");
        }
        if(stockMovementRequest.type() == StockMovementType.STOCK_IN) {
            ProductLockSnapshot productSnapshot = productLock.lockProductForUpdate(stockMovementRequest.productId());
            if(!productSnapshot.active()) {
                throw new InvalidRequestException("Cannot have a STOCK_IN action for an inactive product");
            }
        }
        StockSnapshot currentStock = inventoryStockOperations.getStockSnapshot(stockMovementRequest.productId());
        long quantityBefore = currentStock.quantity();
        long quantityAfter;
        if(stockMovementRequest.type() == StockMovementType.STOCK_IN) {
            if(stockMovementRequest.quantity() == 0) {
                throw new InvalidRequestException("Action quantity cannot be 0");
            }
            quantityAfter = quantityBefore + stockMovementRequest.quantity();
            if(quantityAfter > 1000000) {
                throw new InvalidRequestException("New quantity must not exceed 1.000.000");
            }
        }
        else if(stockMovementRequest.type() == StockMovementType.STOCK_OUT) {
            if(stockMovementRequest.quantity() == 0) {
                throw new InvalidRequestException("Action quantity cannot be 0");
            }
            quantityAfter = quantityBefore - stockMovementRequest.quantity();
            if(quantityAfter < 0) {
                throw new InvalidRequestException("New quantity cannot be negative");
            }
        }
        else {
            if(stockMovementRequest.quantity().equals(quantityBefore)) {
                throw new InvalidRequestException("Adjusted quantity cannot be the same as the quantityBefore");
            }
            quantityAfter = stockMovementRequest.quantity();
        }
        long quantityChanged = quantityAfter - quantityBefore;
        StockSnapshot updatedStock = inventoryStockOperations.updateQuantity(stockMovementRequest.productId(), quantityAfter, currentStock.version());
        StockMovement stockMovement = new StockMovement(updatedStock.inventoryId(), updatedStock.version(), stockMovementRequest.type(),
                quantityBefore, quantityAfter, quantityChanged, stockMovementRequest.reason(), userSubHash, null);
        StockMovement managedStockMovement = stockMovementRepository.save(stockMovement);
        StockMovementResponse stockMovementResponse = stockMovementMapper.stockMovementToStockMovementResponse(managedStockMovement, stockMovementRequest.productId());
        idempotencyOperations.complete(userSubHash, idempotencyKeyHash, 201, objectMapper.valueToTree(stockMovementResponse));
        return stockMovementResponse;
    }

    @Transactional(readOnly = true)
    public StockMovementResponse findStockMovementById(Long stockMovementId) {
        StockMovement existingStockMovement = stockMovementRepository.findById(stockMovementId)
                .orElseThrow(() -> new ResourceNotFoundException("A stockMovement with that id does not exist"));
        Long productId = inventoryLookup.findProductIdByInventoryId(existingStockMovement.getInventoryId());
        return stockMovementMapper.stockMovementToStockMovementResponse(existingStockMovement, productId);
    }

    @Transactional(readOnly = true)
    public Page<StockMovementResponse> findStockMovementUsingFilters(int page, int size, Long productId, StockMovementType movementType, String createdBySub,
                                                                     Instant fromDate, Instant toDate, String sortProperties) {
        Long inventoryIdFilter = null;
        if(productId != null) {
            inventoryIdFilter = inventoryLookup.findInventoryIdByProductId(productId);
        }
        if(createdBySub == null || createdBySub.isBlank()) {
            createdBySub = "";
        } else createdBySub = hasher.hash(createdBySub);
        if(fromDate != null && toDate != null) {
            if(fromDate.equals(toDate) || fromDate.isAfter(toDate)) {
                throw new InvalidRequestException("FromDate must be before toDate");
            }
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
        if(!field.equals("id") && !field.equals("createdat") && !field.equals("type")) {
            throw new InvalidSortException("Sort field is invalid");
        }
        if(field.equals("createdat")) {
            field = "createdAt";
        }
        if(field.equals("type")) {
            field = "stockMovementType";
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
        Page<StockMovement> stockMovementPage = stockMovementRepository.findStockMovementUsingFilters(inventoryIdFilter, movementType, createdBySub, fromDate, toDate, pageable);
        List<Long> inventoryIds = stockMovementPage.getContent().stream()
                .map(StockMovement::getInventoryId)
                .distinct()
                .toList();
        Map<Long,Long> inventoryIdToProductId = inventoryLookup.findProductIdsByInventoryIds(inventoryIds);
        return stockMovementPage.map(stockMovement -> {
            Long movementProductId = inventoryIdToProductId.get(stockMovement.getInventoryId());

            return stockMovementMapper.stockMovementToStockMovementResponse(stockMovement, movementProductId);
        });
    }

    @Transactional
    public StockMovementResponse correctStockMovement(Long stockMovementId, CorrectionRequest correctionRequest, String idempotencyKey) {
        String currentUserSubject = currentUserProvider.getCurrentUserSubject();
        String userSubHash = hasher.hash(currentUserSubject);
        if(idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidRequestException("IdempotencyKey header cannot be null or blank");
        }
        if(idempotencyKey.length() > 255) {
            throw new InvalidRequestException("IdempotencyKey header cannot exceed 255 characters");
        }
        String idempotencyKeyHash = hasher.hash(idempotencyKey);
        ObjectNode requestNode = objectMapper.createObjectNode();
        requestNode.put("stockMovementId", stockMovementId);
        requestNode.put("quantity", correctionRequest.quantity());
        requestNode.put("reason", correctionRequest.reason());
        String requestHash = hasher.hash(requestNode.toString());
        Optional<IdempotencyResponse> existingResponse = idempotencyOperations.start(userSubHash, idempotencyKeyHash, requestHash);
        if(existingResponse.isPresent()) {
            IdempotencyResponse idempotencyResponse = existingResponse.get();
            JsonNode responseBody = idempotencyResponse.responseBody();
            return objectMapper.convertValue(responseBody, StockMovementResponse.class);
        }
        StockMovement existingStockMovement = stockMovementRepository.findById(stockMovementId)
                .orElseThrow(() -> new ResourceNotFoundException("A stockMovement with that id does not exist"));
        if(stockMovementRepository.existsByCorrectionOfId(stockMovementId)) {
            throw new EntityAlreadyExistsException("Cannot correct an already corrected stockMovement");
        }
        Long productId = inventoryLookup.findProductIdByInventoryId(existingStockMovement.getInventoryId());
        StockSnapshot currentStock = inventoryStockOperations.getStockSnapshot(productId);
        if(correctionRequest.quantity().equals(currentStock.quantity())) {
            throw new InvalidRequestException("Adjusted quantity cannot be the same as the quantityBefore");
        }
        long quantityBefore = currentStock.quantity();
        long quantityAfter = correctionRequest.quantity();
        long quantityChanged = quantityAfter - quantityBefore;
        StockSnapshot updatedStock = inventoryStockOperations.updateQuantity(productId, quantityAfter, currentStock.version());
        StockMovement adjustment = new StockMovement(existingStockMovement.getInventoryId(), updatedStock.version(), StockMovementType.ADJUSTMENT, quantityBefore, quantityAfter, quantityChanged,
                correctionRequest.reason(), userSubHash, existingStockMovement.getId());
        StockMovement managedAdjustment = stockMovementRepository.save(adjustment);
        StockMovementResponse stockMovementResponse = stockMovementMapper.stockMovementToStockMovementResponse(managedAdjustment, productId);
        idempotencyOperations.complete(userSubHash, idempotencyKeyHash, 201, objectMapper.valueToTree(stockMovementResponse));
        return stockMovementResponse;
    }
}