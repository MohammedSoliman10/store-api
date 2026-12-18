package com.store.exception;

public class CategoryInUseException extends ConflictException {

    public CategoryInUseException(Long categoryId, long productCount) {
        super("category " + categoryId + " still has " + productCount + " products and cannot be deleted");
    }
}
