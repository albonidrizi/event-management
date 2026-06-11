package com.example.eventmanagement.exception;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;


@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    @Override
    public Response toResponse(Throwable exception) {
        int status = Response.Status.INTERNAL_SERVER_ERROR.getStatusCode();
        String errorCode = "INTERNAL_SERVER_ERROR";
        String message = "An unexpected error occurred";

        if (exception instanceof ApiException) {
            ApiException apiException = (ApiException) exception;
            status = apiException.getStatus();
            errorCode = apiException.getErrorCode();
            message = exception.getMessage();
        } else if (exception instanceof WebApplicationException) {
            WebApplicationException webException = (WebApplicationException) exception;
            status = webException.getResponse().getStatus();
            errorCode = "HTTP_ERROR";
            message = exception.getMessage() != null ? exception.getMessage() : "Request could not be processed";
        }

        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(errorCode, message))
                .build();
    }
}
