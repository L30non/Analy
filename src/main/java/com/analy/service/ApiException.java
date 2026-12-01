package com.analy.service;

/** A user-facing validation error; returned to the browser as HTTP 400 with its message. */
public class ApiException extends RuntimeException {
    public ApiException(String message) {
        super(message);
    }
}
