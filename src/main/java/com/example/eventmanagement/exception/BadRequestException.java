package com.example.eventmanagement.exception;

import javax.ws.rs.core.Response;

public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(Response.Status.BAD_REQUEST.getStatusCode(), "VALIDATION_ERROR", message);
    }
}
