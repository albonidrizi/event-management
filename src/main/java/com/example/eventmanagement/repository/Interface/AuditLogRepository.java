package com.example.eventmanagement.repository.Interface;

import java.sql.Connection;
import java.util.List;

import com.example.eventmanagement.dto.response.AuditLogResponse;

public interface AuditLogRepository {

    void save(Connection connection, String entityName, Long entityId, String action, String details, String changedBy);

    List<AuditLogResponse> findAll();
}
