package com.store.exception;

public class DuplicateCategoryNameException extends ConflictException {

    public DuplicateCategoryNameException(String name) {
        super("a category with the name '" + name + "' already exists");
    }
}
