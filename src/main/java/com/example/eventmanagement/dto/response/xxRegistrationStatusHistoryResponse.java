package com.example.eventmanagement.dto.response;

import java.time.LocalDateTime;

/**
 * Response DTO që përfaqëson një ndryshim të statusit
 * të një event registration.
 *
 * Përdoret për të parë historinë e statuseve, për shembull:
 * REGISTERED -> ATTENDED
 * REGISTERED -> CANCELLED
 */
public class xxRegistrationStatusHistoryResponse {

    private Long id;
    private Long registrationId;
    private String oldStatus;
    private String newStatus;
    private LocalDateTime changedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(Long registrationId) {
        this.registrationId = registrationId;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(String oldStatus) {
        this.oldStatus = oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
