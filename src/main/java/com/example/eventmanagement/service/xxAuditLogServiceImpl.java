package com.example.eventmanagement.service;

import java.util.List;

import com.example.eventmanagement.dto.response.xxAuditLogResponse;
import com.example.eventmanagement.repository.Interface.AuditLogRepository;
import com.example.eventmanagement.repository.xxJdbcAuditLogRepository;
import com.example.eventmanagement.service.Interface.AuditLogService;

/**
 * Service implementation për audit logs.
 *
 * Kjo klasë ndodhet mes Resource dhe Repository.
 * Resource thërret këtë service, ndërsa service përdor repository
 * për të lexuar audit logs nga databaza.
 */
public class xxAuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public xxAuditLogServiceImpl() {
        this(new xxJdbcAuditLogRepository());
    }

    public xxAuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public List<xxAuditLogResponse> getAuditLogs() {
        return auditLogRepository.findAll();
    }
}
