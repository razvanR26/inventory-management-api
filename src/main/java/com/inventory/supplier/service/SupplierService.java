package com.inventory.supplier.service;

import com.inventory.common.exception.*;
import com.inventory.productsupplier.api.ProductSupplierAssociationManager;
import com.inventory.supplier.dto.request.SupplierCreationRequest;
import com.inventory.supplier.dto.request.SupplierPatchRequest;
import com.inventory.supplier.dto.response.SupplierResponse;
import com.inventory.supplier.entity.Supplier;
import com.inventory.supplier.mapper.SupplierMapper;
import com.inventory.supplier.repository.SupplierRepository;
import jakarta.validation.Validator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final SupplierMapper supplierMapper;
    private final Validator validator;
    private final ProductSupplierAssociationManager productSupplierAssociationManager;

    public SupplierService(SupplierRepository supplierRepository, SupplierMapper supplierMapper, Validator validator, ProductSupplierAssociationManager productSupplierAssociationManager) {
        this.supplierRepository = supplierRepository;
        this.supplierMapper = supplierMapper;
        this.validator = validator;
        this.productSupplierAssociationManager = productSupplierAssociationManager;
    }

    @Transactional
    public SupplierResponse createSupplier(SupplierCreationRequest supplierCreationRequest) {
        if(supplierRepository.existsByNameIgnoreCase(supplierCreationRequest.name())) {
            throw new EntityAlreadyExistsException("A supplier with that name already exists");
        }
        Supplier newSupplier = new Supplier();
        newSupplier.setName(supplierCreationRequest.name());
        newSupplier.setEmail(supplierCreationRequest.email());
        newSupplier.setAddress(supplierCreationRequest.address());
        if(supplierCreationRequest.telephone() != null) {
            validateTelephoneFormat(supplierCreationRequest.telephone());
        }
        newSupplier.setTelephone(supplierCreationRequest.telephone());
        Supplier managedNewSupplier = supplierRepository.save(newSupplier);
        return supplierMapper.supplierToSupplierResponse(managedNewSupplier);
    }

    @Transactional(readOnly = true)
    public SupplierResponse findSupplierById(Long id) {
        return supplierMapper.supplierToSupplierResponse(findSupplierByIdOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Page<SupplierResponse> findSuppliersUsingFilters(int page, int size, boolean active, String name, String email, String sortProperties) {
        if(name == null) {
            name = "";
        } else {
            name = name.strip();
        }
        if(email == null) {
            email = "";
        } else {
            email = email.strip();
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
        Page<Supplier> supplierPage = supplierRepository.findSupplierUsingFilters(active, name, email, pageable);
        return supplierPage.map(supplierMapper::supplierToSupplierResponse);
    }

    @Transactional
    public SupplierResponse updateSupplier(Long id, SupplierPatchRequest supplierPatchRequest) {
        Supplier supplierToUpdate = findSupplierByIdOrThrow(id);
        if(!supplierPatchRequest.getName().isPresent() && !supplierPatchRequest.getEmail().isPresent()
                && !supplierPatchRequest.getAddress().isPresent() && !supplierPatchRequest.getTelephone().isPresent()) {
            throw new InvalidRequestException("Cannot send an empty request");
        }
        String nameValue = supplierPatchRequest.getName().getValue();
        String emailValue = supplierPatchRequest.getEmail().getValue();
        String addressValue = supplierPatchRequest.getAddress().getValue();
        String telephoneValue = supplierPatchRequest.getTelephone().getValue();
        if(supplierPatchRequest.getName().isPresent()) {
            if(nameValue == null) {
                throw new InvalidRequestException("Name cannot be null");
            } else nameValue = nameValue.strip();
            if(nameValue.isBlank()) {
                throw new InvalidRequestException("Name cannot be empty");
            }
            if(nameValue.length() < 3 || nameValue.length() > 100) {
                throw new InvalidRequestException("Name must be between 3 and 100 characters");
            }
            if(supplierRepository.existsByNameIgnoreCaseAndIdNot(nameValue, id)) {
                throw new EntityAlreadyExistsException("A supplier with that name already exists");
            }
        }
        if(supplierPatchRequest.getEmail().isPresent()) {
            if(emailValue != null) {
                emailValue = emailValue.strip();
                if(emailValue.isBlank()) {
                    throw new InvalidRequestException("Sent email cannot be empty");
                }
                if(emailValue.length() > 254) {
                    throw new InvalidRequestException("Email cannot exceed 254 characters");
                }
                if(!validator.validateValue(Supplier.class, "email", emailValue).isEmpty()) {
                    throw new InvalidRequestException("Sent email does not have a valid format");
                }
            }
        }
        if(supplierPatchRequest.getAddress().isPresent()) {
            if(addressValue != null) {
                addressValue = addressValue.strip();
                if(addressValue.isBlank()) {
                    throw new InvalidRequestException("Sent address cannot be empty");
                }
                if(addressValue.length() > 250) {
                    throw new InvalidRequestException("Address cannot exceed 250 characters");
                }
            }
        }
        if(supplierPatchRequest.getTelephone().isPresent()) {
            if (telephoneValue != null) {
                telephoneValue = telephoneValue.strip();
                if (telephoneValue.isBlank()) {
                    throw new InvalidRequestException("Sent telephone cannot be empty");
                }
                if (telephoneValue.length() > 30) {
                    throw new InvalidRequestException("Telephone cannot exceed 30 characters");
                }
                validateTelephoneFormat(telephoneValue);
            }
        }
        if(supplierPatchRequest.getName().isPresent()) {
            supplierToUpdate.setName(nameValue);
        }
        if(supplierPatchRequest.getEmail().isPresent()) {
            supplierToUpdate.setEmail(emailValue);
        }
        if(supplierPatchRequest.getAddress().isPresent()) {
            supplierToUpdate.setAddress(addressValue);
        }
        if(supplierPatchRequest.getTelephone().isPresent()) {
            supplierToUpdate.setTelephone(telephoneValue);
        }
        return supplierMapper.supplierToSupplierResponse(supplierToUpdate);
    }

    @Transactional
    public SupplierResponse activateSupplier(Long id) {
        Supplier existingSupplier = supplierRepository.findByIdAndLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("A supplier with that id does not exist"));
        if(existingSupplier.isActive()) {
            throw new EntityAlreadyActiveException("Cannot activate an already active supplier");
        }
        existingSupplier.activate();
        return supplierMapper.supplierToSupplierResponse(existingSupplier);
    }

    @Transactional
    public SupplierResponse deactivateSupplier(Long id) {
        Supplier existingSupplier = supplierRepository.findByIdAndLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("A supplier with that id does not exist"));
        if(!existingSupplier.isActive()) {
            throw new EntityAlreadyDeactivatedException("Cannot deactivate an already deactivated supplier");
        }
        if(productSupplierAssociationManager.existsActiveAssociationsForSupplier(existingSupplier.getId())) {
            throw new InvalidRequestException("Cannot deactivate a supplier while it has active product associations");
        }
        existingSupplier.deactivate();
        return supplierMapper.supplierToSupplierResponse(existingSupplier);
    }

    private Supplier findSupplierByIdOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("A supplier with that id does not exist"));
    }

    private void validateTelephoneFormat(String telephone) {
        if (!telephone.matches("^(07\\d{8}|\\+[1-9]\\d{0,2}\\d+|00[1-9]\\d{0,2}\\d+)" +
                "(?:\\|(07\\d{8}|\\+[1-9]\\d{0,2}\\d+|00[1-9]\\d{0,2}\\d+))?$")) {
            throw new InvalidRequestException("Sent telephone does not have a valid format");
        }
        String[] telephoneNumbers = telephone.split("\\|");
        for (String telephoneNumber : telephoneNumbers) {
            int prefixLength = 0;
            if (telephoneNumber.startsWith("+")) {
                prefixLength = 1;
            }
            else if (telephoneNumber.startsWith("00")) {
                prefixLength = 2;
            }
            if (prefixLength != 0) {
                if (telephoneNumber.length() - prefixLength > 15) {
                    throw new InvalidRequestException("Sent individual telephone cannot exceed 15 digits");
                }
            }
        }
    }
}