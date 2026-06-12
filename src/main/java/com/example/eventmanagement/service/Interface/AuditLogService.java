package com.example.eventmanagement.service.Interface;

import java.util.List;

import com.example.eventmanagement.dto.response.AuditLogResponse;

public interface AuditLogService {

    List<AuditLogResponse> getAuditLogs();
}
