package com.example.eventmanagement.repository.Interface;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.xxRegistrationStatusHistoryResponse;
import com.example.eventmanagement.model.EventRegistration;

public interface RegistrationRepository {

    List<RegistrationResponse> findAll();

    Optional<RegistrationResponse> findResponseById(Long id);

    Optional<RegistrationResponse> findResponseById(Connection connection, Long id);

    Optional<EventRegistration> findById(Connection connection, Long id);

    Optional<EventRegistration> findByEventAndParticipant(Connection connection, Long eventId, Long participantId);

    Long countActiveRegistrations(Connection connection, Long eventId);

    EventRegistration save(Connection connection, EventRegistration registration);

    EventRegistration save(EventRegistration registration);

    EventRegistration updateStatus(Connection connection, Long id, String status);

    void addStatusHistory(Connection connection, Long registrationId, String oldStatus, String newStatus);

    List<xxRegistrationStatusHistoryResponse> findStatusHistory(Long registrationId);

    EventRegistration update(Long id, EventRegistration registration);

    boolean deleteById(Long id);
}
