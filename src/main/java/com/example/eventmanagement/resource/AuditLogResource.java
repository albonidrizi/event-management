package com.example.eventmanagement.resource;

import java.util.List;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import com.example.eventmanagement.dto.response.AuditLogResponse;
import com.example.eventmanagement.service.AuditLogServiceImpl;
import com.example.eventmanagement.service.Interface.AuditLogService;

// Audit log endpoint for registration-related actions.
@Path("/audit-logs")
@Produces(MediaType.APPLICATION_JSON)
public class AuditLogResource {

    private final AuditLogService auditLogService = new AuditLogServiceImpl();

    @GET
    public List<AuditLogResponse> getAuditLogs() {
        return auditLogService.getAuditLogs();
    }
}
