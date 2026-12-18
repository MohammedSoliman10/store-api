package com.store.exception;

public class CategoryNotFoundException extends NotFoundException {

    public CategoryNotFoundException(Long id) {
        super("no category with id " + id);
    }
}
