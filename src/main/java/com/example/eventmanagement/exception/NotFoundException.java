package com.example.eventmanagement.exception;

import javax.ws.rs.core.Response;

public class NotFoundException extends ApiException {

    public NotFoundException(String message) {
        super(Response.Status.NOT_FOUND.getStatusCode(), "NOT_FOUND", message);
    }
}
