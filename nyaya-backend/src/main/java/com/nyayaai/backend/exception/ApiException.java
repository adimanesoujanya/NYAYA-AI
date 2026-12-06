package com.nyayaai.backend.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base runtime exception carrying an explicit HTTP status code for clean API responses.
 */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
