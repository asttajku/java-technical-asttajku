package com.infinum.technical.marketplace.exception;

public class BadPasswordRequestException extends RuntimeException {
    public BadPasswordRequestException(String message) {
        super(message);
    }
}
