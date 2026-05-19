package com.example.eventmanagement.service;

import java.util.List;

import com.example.eventmanagement.dto.AvailableEventResponse;
import com.example.eventmanagement.dto.EventParticipantResponse;
import com.example.eventmanagement.dto.EventRequest;
import com.example.eventmanagement.dto.EventResponse;
import com.example.eventmanagement.dto.RegisterParticipantRequest;
import com.example.eventmanagement.dto.RegistrationResponse;
import com.example.eventmanagement.dto.RegistrationSummaryResponse;

public interface EventService {

    List<EventResponse> getAllEvents(String status, Long categoryId);

    EventResponse getEventById(Long id);

    EventResponse createEvent(EventRequest request);

    EventResponse updateEvent(Long id, EventRequest request);

    void deleteEvent(Long id);

    RegistrationResponse registerParticipant(Long eventId, RegisterParticipantRequest request);

    RegistrationResponse cancelRegistration(Long eventId, RegisterParticipantRequest request);

    List<EventParticipantResponse> getEventParticipants(Long eventId);

    List<AvailableEventResponse> getAvailableEvents();

    RegistrationSummaryResponse getRegistrationSummary(Long eventId);
}
