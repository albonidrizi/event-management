package com.example.eventmanagement.dto.response;

import java.time.LocalDateTime;

/**
 * Response DTO që përfaqëson një veprim të regjistruar
 * në tabelën audit_log.
 *
 * Tregon çfarë veprimi është bërë, mbi cilin objekt,
 * nga kush dhe në cilën kohë.
 */
public class xxAuditLogResponse {

    private Long id;
    private String entityName;
    private Long entityId;
    private String action;
    private String details;
    private String changedBy;
    private LocalDateTime changedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEntityName() {
        return entityName;
    }

    public void setEntityName(String entityName) {
        this.entityName = entityName;
    }

    public Long getEntityId() {
        return entityId;
    }

    public void setEntityId(Long entityId) {
        this.entityId = entityId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
