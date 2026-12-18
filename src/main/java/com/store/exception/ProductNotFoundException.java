package com.store.exception;

public class ProductNotFoundException extends NotFoundException {

    public ProductNotFoundException(Long id) {
        super("no product with id " + id);
    }
}
