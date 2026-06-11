package com.example.eventmanagement.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import com.example.eventmanagement.dto.response.AvailableEventResponse;
import com.example.eventmanagement.dto.response.xxAuditLogResponse;
import com.example.eventmanagement.dto.response.EventParticipantResponse;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.xxRegistrationStatusHistoryResponse;
import com.example.eventmanagement.dto.response.RegistrationSummaryResponse;
import com.example.eventmanagement.model.Event;
import com.example.eventmanagement.model.EventCategory;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.model.EventStatus;
import com.example.eventmanagement.model.Participant;
import com.example.eventmanagement.model.RegistrationStatus;

final class JdbcMapper {

    private JdbcMapper() {
    }

    static EventCategory mapCategory(ResultSet resultSet) throws SQLException {
        EventCategory category = new EventCategory();
        category.setId(resultSet.getLong("id"));
        category.setName(resultSet.getString("name"));
        category.setActive(resultSet.getBoolean("is_active"));
        category.setCreatedAt(toLocalDateTime(resultSet.getTimestamp("created_at")));
        category.setUpdatedAt(toLocalDateTime(resultSet.getTimestamp("updated_at")));
        return category;
    }

    static Event mapEvent(ResultSet resultSet) throws SQLException {
        Event event = new Event();
        event.setId(resultSet.getLong("id"));
        event.setTitle(resultSet.getString("title"));
        event.setDescription(resultSet.getString("description"));
        event.setCategoryId(resultSet.getLong("category_id"));
        event.setEventDate(toLocalDateTime(resultSet.getTimestamp("event_date")));
        event.setCapacity(resultSet.getInt("capacity"));
        event.setStatus(EventStatus.valueOf(resultSet.getString("status")));
        event.setActive(resultSet.getBoolean("is_active"));
        event.setCreatedAt(toLocalDateTime(resultSet.getTimestamp("created_at")));
        event.setUpdatedAt(toLocalDateTime(resultSet.getTimestamp("updated_at")));
        try {
            event.setCategoryName(resultSet.getString("category_name"));
        } catch (SQLException ignored) {
            event.setCategoryName(null);
        }
        return event;
    }

    static Participant mapParticipant(ResultSet resultSet) throws SQLException {
        Participant participant = new Participant();
        participant.setId(resultSet.getLong("id"));
        participant.setFullName(resultSet.getString("full_name"));
        participant.setEmail(resultSet.getString("email"));
        participant.setPhone(resultSet.getString("phone"));
        participant.setActive(resultSet.getBoolean("is_active"));
        participant.setCreatedAt(toLocalDateTime(resultSet.getTimestamp("created_at")));
        participant.setUpdatedAt(toLocalDateTime(resultSet.getTimestamp("updated_at")));
        return participant;
    }

    static EventRegistration mapRegistration(ResultSet resultSet) throws SQLException {
        EventRegistration registration = new EventRegistration();
        registration.setId(resultSet.getLong("id"));
        registration.setEventId(resultSet.getLong("event_id"));
        registration.setParticipantId(resultSet.getLong("participant_id"));
        registration.setStatus(RegistrationStatus.valueOf(resultSet.getString("status")));
        registration.setCreatedAt(toLocalDateTime(resultSet.getTimestamp("created_at")));
        registration.setUpdatedAt(toLocalDateTime(resultSet.getTimestamp("updated_at")));
        return registration;
    }

    static RegistrationResponse mapRegistrationResponse(ResultSet resultSet) throws SQLException {
        RegistrationResponse response = new RegistrationResponse();
        response.setId(resultSet.getLong("id"));
        response.setEventId(resultSet.getLong("event_id"));
        response.setParticipantId(resultSet.getLong("participant_id"));
        response.setStatus(resultSet.getString("status"));
        response.setCreatedAt(toLocalDateTime(resultSet.getTimestamp("created_at")));
        response.setUpdatedAt(toLocalDateTime(resultSet.getTimestamp("updated_at")));
        response.setEventTitle(resultSet.getString("event_title"));
        response.setParticipantName(resultSet.getString("participant_name"));
        response.setParticipantEmail(resultSet.getString("participant_email"));
        return response;
    }

    static EventParticipantResponse mapEventParticipant(ResultSet resultSet) throws SQLException {
        EventParticipantResponse response = new EventParticipantResponse();
        response.setParticipantId(resultSet.getLong("participant_id"));
        response.setFullName(resultSet.getString("full_name"));
        response.setEmail(resultSet.getString("email"));
        response.setPhone(resultSet.getString("phone"));
        response.setRegistrationStatus(resultSet.getString("registration_status"));
        return response;
    }

    static AvailableEventResponse mapAvailableEvent(ResultSet resultSet) throws SQLException {
        AvailableEventResponse response = new AvailableEventResponse();
        response.setId(resultSet.getLong("id"));
        response.setTitle(resultSet.getString("title"));
        response.setCategoryName(resultSet.getString("category_name"));
        response.setEventDate(toLocalDateTime(resultSet.getTimestamp("event_date")));
        response.setCapacity(resultSet.getInt("capacity"));
        response.setRegistered(resultSet.getLong("registered"));
        response.setRemaining(resultSet.getLong("remaining"));
        return response;
    }

    static RegistrationSummaryResponse mapRegistrationSummary(ResultSet resultSet) throws SQLException {
        RegistrationSummaryResponse response = new RegistrationSummaryResponse();
        response.setEventId(resultSet.getLong("event_id"));
        response.setEventTitle(resultSet.getString("event_title"));
        response.setCapacity(resultSet.getInt("capacity"));
        response.setTotalRegistrations(resultSet.getLong("total_registrations"));
        response.setRegistered(resultSet.getLong("registered"));
        response.setAttended(resultSet.getLong("attended"));
        response.setCancelled(resultSet.getLong("cancelled"));
        response.setRemaining(resultSet.getLong("remaining"));
        response.setAttendanceRate(resultSet.getDouble("attendance_rate"));
        return response;
    }



    static xxRegistrationStatusHistoryResponse mapStatusHistory(ResultSet resultSet) throws SQLException {
        xxRegistrationStatusHistoryResponse response = new xxRegistrationStatusHistoryResponse();
        response.setId(resultSet.getLong("id"));
        response.setRegistrationId(resultSet.getLong("registration_id"));
        response.setOldStatus(resultSet.getString("old_status"));
        response.setNewStatus(resultSet.getString("new_status"));
        response.setChangedAt(toLocalDateTime(resultSet.getTimestamp("changed_at")));
        return response;
    }

    static xxAuditLogResponse mapAuditLog(ResultSet resultSet) throws SQLException {
        xxAuditLogResponse response = new xxAuditLogResponse();
        response.setId(resultSet.getLong("id"));
        response.setEntityName(resultSet.getString("entity_name"));
        response.setEntityId(resultSet.getLong("entity_id"));
        response.setAction(resultSet.getString("action"));
        response.setDetails(resultSet.getString("details"));
        response.setChangedBy(resultSet.getString("changed_by"));
        response.setChangedAt(toLocalDateTime(resultSet.getTimestamp("changed_at")));
        return response;
    }

    static Timestamp timestamp(LocalDateTime dateTime) {
        return dateTime == null ? null : Timestamp.valueOf(dateTime);
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
