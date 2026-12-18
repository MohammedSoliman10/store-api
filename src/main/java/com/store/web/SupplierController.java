package com.store.web;

import com.store.service.ProductService;
import com.store.service.SupplierService;
import com.store.web.dto.CreateSupplierRequest;
import com.store.web.dto.ProductDto;
import com.store.web.dto.SupplierDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService service;
    private final ProductService productService;

    public SupplierController(SupplierService service, ProductService productService) {
        this.service = service;
        this.productService = productService;
    }

    @GetMapping
    public List<SupplierDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public SupplierDto findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<SupplierDto> create(@Valid @RequestBody CreateSupplierRequest request) {
        SupplierDto created = service.create(request);
        return ResponseEntity
                .created(URI.create("/api/suppliers/" + created.id()))
                .body(created);
    }

    @GetMapping("/{id}/products")
    public List<ProductDto> findProducts(@PathVariable Long id) {
        return productService.findProductsBySupplier(id);
    }

    @PutMapping("/{id}")
    public SupplierDto update(@PathVariable Long id, @Valid @RequestBody CreateSupplierRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
