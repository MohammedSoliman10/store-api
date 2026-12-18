package com.store.exception;

public class InsufficientStockException extends ConflictException {

    public InsufficientStockException(Long productId, int available, int requested) {
        super("cannot sell " + requested + " units of product " + productId
                + ": only " + available + " in stock");
    }
}
