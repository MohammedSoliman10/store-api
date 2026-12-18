package com.store.service;

import com.store.exception.DuplicateSupplierNameException;
import com.store.exception.SupplierInUseException;
import com.store.exception.SupplierNotFoundException;
import com.store.model.Supplier;
import com.store.repository.ProductRepository;
import com.store.repository.SupplierRepository;
import com.store.web.dto.CreateSupplierRequest;
import com.store.web.dto.SupplierDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class SupplierService {

    private static final Logger log = LoggerFactory.getLogger(SupplierService.class);

    private final SupplierRepository repository;
    private final ProductRepository productRepository;

    public SupplierService(SupplierRepository repository, ProductRepository productRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
    }

    public List<SupplierDto> findAll() {
        List<SupplierDto> result = new ArrayList<>();
        for (Supplier supplier : repository.findAll()) {
            result.add(toDto(supplier));
        }
        return result;
    }

    public SupplierDto findById(Long id) {
        return toDto(getSupplier(id));
    }

    public SupplierDto create(CreateSupplierRequest request) {
        if (repository.existsByNameIgnoreCase(request.name())) {
            log.warn("refused to create supplier with duplicate name {}", request.name());
            throw new DuplicateSupplierNameException(request.name());
        }
        Supplier created = repository.save(new Supplier(request.name(), request.phone(), request.city()));
        log.info("created supplier {}", created.getId());
        return toDto(created);
    }

    public SupplierDto update(Long id, CreateSupplierRequest request) {
        Supplier supplier = getSupplier(id);
        if (!supplier.getName().equalsIgnoreCase(request.name())
                && repository.existsByNameIgnoreCase(request.name())) {
            log.warn("refused to rename supplier {} to duplicate name {}", id, request.name());
            throw new DuplicateSupplierNameException(request.name());
        }
        supplier.setName(request.name());
        supplier.setPhone(request.phone());
        supplier.setCity(request.city());
        Supplier updated = repository.save(supplier);
        log.info("updated supplier {}", id);
        return toDto(updated);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            log.warn("refused to delete missing supplier {}", id);
            throw new SupplierNotFoundException(id);
        }
        if (productRepository.existsBySupplierId(id)) {
            long productCount = productRepository.countBySupplierId(id);
            log.warn("refused to delete supplier {} which still has {} products", id, productCount);
            throw new SupplierInUseException(id, productCount);
        }
        repository.deleteById(id);
        log.info("deleted supplier {}", id);
    }

    private Supplier getSupplier(Long id) {
        Optional<Supplier> supplier = repository.findById(id);
        if (supplier.isEmpty()) {
            log.warn("supplier {} not found", id);
            throw new SupplierNotFoundException(id);
        }
        return supplier.get();
    }

    private SupplierDto toDto(Supplier supplier) {
        return new SupplierDto(supplier.getId(), supplier.getName(), supplier.getPhone(), supplier.getCity());
    }
}
