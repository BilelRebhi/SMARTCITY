package com.smartcity.urbanincident.exception;

import org.springframework.http.HttpStatus;

/** Business-rule violation (e.g. one work order per incident, review only from REPORTED). */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
