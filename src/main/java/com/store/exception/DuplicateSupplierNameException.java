package com.store.exception;

public class DuplicateSupplierNameException extends ConflictException {

    public DuplicateSupplierNameException(String name) {
        super("a supplier with the name '" + name + "' already exists");
    }
}
