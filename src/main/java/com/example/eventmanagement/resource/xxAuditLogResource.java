package com.example.eventmanagement.resource;

import java.util.List;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import com.example.eventmanagement.dto.response.xxAuditLogResponse;
import com.example.eventmanagement.service.xxAuditLogServiceImpl;
import com.example.eventmanagement.service.Interface.AuditLogService;

//3. xxAuditLogResource — Add Audit Columns/Table
@Path("/audit-logs")
@Produces(MediaType.APPLICATION_JSON)
public class xxAuditLogResource {

    private final AuditLogService auditLogService = new xxAuditLogServiceImpl();

    @GET
    public List<xxAuditLogResponse> getAuditLogs() {
        return auditLogService.getAuditLogs();
    }
}
