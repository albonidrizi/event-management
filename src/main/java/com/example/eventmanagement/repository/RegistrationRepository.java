package com.example.eventmanagement.repository;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.dto.RegistrationResponse;
import com.example.eventmanagement.model.EventRegistration;

public interface RegistrationRepository {

    List<RegistrationResponse> findAll();

    Optional<RegistrationResponse> findResponseById(Long id);

    Optional<EventRegistration> findById(Connection connection, Long id);

    Optional<EventRegistration> findByEventAndParticipant(Connection connection, Long eventId, Long participantId);

    Long countActiveRegistrations(Connection connection, Long eventId);

    EventRegistration save(Connection connection, EventRegistration registration);

    EventRegistration save(EventRegistration registration);

    EventRegistration updateStatus(Connection connection, Long id, String status);

    EventRegistration update(Long id, EventRegistration registration);

    boolean deleteById(Long id);
}
