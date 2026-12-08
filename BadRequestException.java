package com.example.usermanagement.exception;

/** Thrown for semantically invalid requests, e.g. unknown sort field (HTTP 400). */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
