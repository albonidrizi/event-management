package com.example.eventmanagement.repository;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.dto.AvailableEventResponse;
import com.example.eventmanagement.dto.EventParticipantResponse;
import com.example.eventmanagement.dto.RegistrationSummaryResponse;
import com.example.eventmanagement.model.Event;

public interface EventRepository {

    List<Event> findAll(String status, Long categoryId);

    Optional<Event> findById(Long id);

    Optional<Event> findById(Connection connection, Long id);

    Event save(Event event);

    Event update(Long id, Event event);

    boolean softDeleteById(Long id);

    boolean hasActiveRegistrations(Long eventId);

    List<EventParticipantResponse> findParticipantsByEventId(Long eventId);

    List<AvailableEventResponse> findAvailableEvents();

    RegistrationSummaryResponse getRegistrationSummary(Long eventId);
}
