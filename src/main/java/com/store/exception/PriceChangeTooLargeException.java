package com.store.exception;

public class PriceChangeTooLargeException extends ConflictException {

    public PriceChangeTooLargeException(long currentPrice, long requestedPrice) {
        super("price can change by at most 50% in one update (current "
                + currentPrice + ", requested " + requestedPrice + ")");
    }
}
