package com.example.eventmanagement.service.Interface;

import java.util.List;

import com.example.eventmanagement.dto.response.AvailableEventResponse;
import com.example.eventmanagement.dto.response.EventParticipantResponse;
import com.example.eventmanagement.dto.request.xxBulkRegistrationRequest;
import com.example.eventmanagement.dto.request.EventRequest;
import com.example.eventmanagement.dto.response.EventResponse;
import com.example.eventmanagement.dto.response.xxPageResponse;
import com.example.eventmanagement.dto.request.RegisterParticipantRequest;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.RegistrationSummaryResponse;

public interface EventService {

    List<EventResponse> getAllEvents(String status, Long categoryId);

    xxPageResponse<EventResponse> searchEvents(String search, String status, Long categoryId, int page, int size);

    EventResponse getEventById(Long id);

    EventResponse createEvent(EventRequest request);

    EventResponse updateEvent(Long id, EventRequest request);

    void deleteEvent(Long id);

    RegistrationResponse registerParticipant(Long eventId, RegisterParticipantRequest request);

    List<RegistrationResponse> registerParticipantsBulk(Long eventId, xxBulkRegistrationRequest request);

    RegistrationResponse cancelRegistration(Long eventId, RegisterParticipantRequest request);

    List<EventParticipantResponse> getEventParticipants(Long eventId);

    String exportEventParticipantsCsv(Long eventId);

    List<AvailableEventResponse> getAvailableEvents();

    RegistrationSummaryResponse getRegistrationSummary(Long eventId);
}
