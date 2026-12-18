package com.store.exception;

public class DuplicateProductNameException extends ConflictException {

    public DuplicateProductNameException(String name) {
        super("a product with the name '" + name + "' already exists");
    }
}
