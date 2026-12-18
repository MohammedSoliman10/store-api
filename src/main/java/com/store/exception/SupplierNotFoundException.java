package com.store.exception;

public class SupplierNotFoundException extends NotFoundException {

    public SupplierNotFoundException(Long id) {
        super("no supplier with id " + id);
    }
}
