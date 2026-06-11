package com.example.eventmanagement.service.Interface;

import java.util.List;

import com.example.eventmanagement.dto.response.xxAuditLogResponse;

public interface AuditLogService {

    List<xxAuditLogResponse> getAuditLogs();
}
