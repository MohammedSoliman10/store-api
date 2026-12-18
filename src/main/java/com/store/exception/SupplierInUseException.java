package com.store.exception;

public class SupplierInUseException extends ConflictException {

    public SupplierInUseException(Long supplierId, long productCount) {
        super("supplier " + supplierId + " still has " + productCount + " products and cannot be deleted");
    }
}
