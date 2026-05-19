package com.example.eventmanagement.exception;

import javax.ws.rs.core.Response;

public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(Response.Status.CONFLICT.getStatusCode(), "BUSINESS_CONFLICT", message);
    }
}
