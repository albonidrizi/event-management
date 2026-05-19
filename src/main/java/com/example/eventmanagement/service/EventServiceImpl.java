package com.example.eventmanagement.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.dto.AvailableEventResponse;
import com.example.eventmanagement.dto.EventParticipantResponse;
import com.example.eventmanagement.dto.EventRequest;
import com.example.eventmanagement.dto.EventResponse;
import com.example.eventmanagement.dto.RegisterParticipantRequest;
import com.example.eventmanagement.dto.RegistrationResponse;
import com.example.eventmanagement.dto.RegistrationSummaryResponse;
import com.example.eventmanagement.exception.BadRequestException;
import com.example.eventmanagement.exception.ConflictException;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.exception.NotFoundException;
import com.example.eventmanagement.model.Event;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.model.EventStatus;
import com.example.eventmanagement.model.RegistrationStatus;
import com.example.eventmanagement.repository.EventCategoryRepository;
import com.example.eventmanagement.repository.EventRepository;
import com.example.eventmanagement.repository.JdbcEventCategoryRepository;
import com.example.eventmanagement.repository.JdbcEventRepository;
import com.example.eventmanagement.repository.JdbcParticipantRepository;
import com.example.eventmanagement.repository.JdbcRegistrationRepository;
import com.example.eventmanagement.repository.ParticipantRepository;
import com.example.eventmanagement.repository.RegistrationRepository;

public class EventServiceImpl implements EventService {

    private static final Set<String> EVENT_STATUSES = java.util.Arrays.stream(EventStatus.values())
            .map(Enum::name)
            .collect(Collectors.toSet());

    private final EventRepository eventRepository;
    private final EventCategoryRepository categoryRepository;
    private final ParticipantRepository participantRepository;
    private final RegistrationRepository registrationRepository;

    public EventServiceImpl() {
        this(new JdbcEventRepository(), new JdbcEventCategoryRepository(),
                new JdbcParticipantRepository(), new JdbcRegistrationRepository());
    }

    public EventServiceImpl(EventRepository eventRepository,
                            EventCategoryRepository categoryRepository,
                            ParticipantRepository participantRepository,
                            RegistrationRepository registrationRepository) {
        this.eventRepository = eventRepository;
        this.categoryRepository = categoryRepository;
        this.participantRepository = participantRepository;
        this.registrationRepository = registrationRepository;
    }

    @Override
    public List<EventResponse> getAllEvents(String status, Long categoryId) {
        if (status != null && !status.isBlank() && !EVENT_STATUSES.contains(status.toUpperCase())) {
            throw new BadRequestException("Invalid event status filter");
        }
        String normalizedStatus = status == null || status.isBlank() ? null : status.toUpperCase();
        return eventRepository.findAll(normalizedStatus, categoryId).stream()
                .map(DtoMapper::toEventResponse)
                .collect(Collectors.toList());
    }

    @Override
    public EventResponse getEventById(Long id) {
        Event event = eventRepository.findById(id).orElseThrow(() -> new NotFoundException("Event not found"));
        return DtoMapper.toEventResponse(event);
    }

    @Override
    public EventResponse createEvent(EventRequest request) {
        validateEventRequest(request);
        categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new BadRequestException("Category does not exist"));
        Event saved = eventRepository.save(toEvent(request));
        return getEventById(saved.getId());
    }

    @Override
    public EventResponse updateEvent(Long id, EventRequest request) {
        validateEventRequest(request);
        eventRepository.findById(id).orElseThrow(() -> new NotFoundException("Event not found"));
        categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new BadRequestException("Category does not exist"));
        if (eventRepository.update(id, toEvent(request)) == null) {
            throw new NotFoundException("Event not found");
        }
        return getEventById(id);
    }

    @Override
    public void deleteEvent(Long id) {
        eventRepository.findById(id).orElseThrow(() -> new NotFoundException("Event not found"));
        if (eventRepository.hasActiveRegistrations(id)) {
            throw new ConflictException("Event has active registrations and cannot be deleted");
        }
        if (!eventRepository.softDeleteById(id)) {
            throw new NotFoundException("Event not found");
        }
    }

    @Override
    public RegistrationResponse registerParticipant(Long eventId, RegisterParticipantRequest request) {
        if (request == null || request.getParticipantId() == null) {
            throw new BadRequestException("participantId is required");
        }

        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Event event = eventRepository.findById(connection, eventId)
                        .orElseThrow(() -> new NotFoundException("Event not found"));
                participantRepository.findById(connection, request.getParticipantId())
                        .orElseThrow(() -> new NotFoundException("Participant not found"));

                if (event.getStatus() != EventStatus.ACTIVE) {
                    throw new ConflictException("Only ACTIVE events accept registrations");
                }
                if (event.getEventDate().isBefore(LocalDateTime.now())) {
                    throw new ConflictException("Cannot register for past events");
                }

                registrationRepository.findByEventAndParticipant(connection, eventId, request.getParticipantId())
                        .ifPresent(existing -> {
                            if (existing.getStatus() == RegistrationStatus.REGISTERED
                                    || existing.getStatus() == RegistrationStatus.ATTENDED) {
                                throw new ConflictException("Participant is already registered for this event");
                            }
                        });

                Long registered = registrationRepository.countActiveRegistrations(connection, eventId);
                if (registered >= event.getCapacity()) {
                    throw new ConflictException("Event capacity is full");
                }

                EventRegistration registration = new EventRegistration();
                registration.setEventId(eventId);
                registration.setParticipantId(request.getParticipantId());
                registration.setStatus(RegistrationStatus.REGISTERED);
                EventRegistration saved = registrationRepository.save(connection, registration);
                connection.commit();
                return registrationRepository.findResponseById(saved.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(saved));
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not register participant", e);
        }
    }

    @Override
    public RegistrationResponse cancelRegistration(Long eventId, RegisterParticipantRequest request) {
        if (request == null || request.getParticipantId() == null) {
            throw new BadRequestException("participantId is required");
        }

        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            try {
                eventRepository.findById(connection, eventId).orElseThrow(() -> new NotFoundException("Event not found"));
                participantRepository.findById(connection, request.getParticipantId())
                        .orElseThrow(() -> new NotFoundException("Participant not found"));
                EventRegistration registration = registrationRepository.findByEventAndParticipant(connection, eventId, request.getParticipantId())
                        .orElseThrow(() -> new NotFoundException("Registration not found"));
                if (registration.getStatus() == RegistrationStatus.ATTENDED) {
                    throw new ConflictException("Attended registrations cannot be cancelled");
                }
                if (registration.getStatus() == RegistrationStatus.CANCELLED) {
                    throw new ConflictException("Registration is already cancelled");
                }

                EventRegistration updated = registrationRepository.updateStatus(connection, registration.getId(), RegistrationStatus.CANCELLED.name());
                connection.commit();
                return registrationRepository.findResponseById(updated.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(updated));
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not cancel registration", e);
        }
    }

    @Override
    public List<EventParticipantResponse> getEventParticipants(Long eventId) {
        eventRepository.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found"));
        return eventRepository.findParticipantsByEventId(eventId);
    }

    @Override
    public List<AvailableEventResponse> getAvailableEvents() {
        return eventRepository.findAvailableEvents();
    }

    @Override
    public RegistrationSummaryResponse getRegistrationSummary(Long eventId) {
        eventRepository.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found"));
        RegistrationSummaryResponse summary = eventRepository.getRegistrationSummary(eventId);
        if (summary == null) {
            throw new NotFoundException("Event not found");
        }
        return summary;
    }

    private void validateEventRequest(EventRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new BadRequestException("Title is required");
        }
        if (request.getCategoryId() == null) {
            throw new BadRequestException("categoryId is required");
        }
        if (request.getEventDate() == null) {
            throw new BadRequestException("eventDate is required");
        }
        if (request.getEventDate().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("eventDate must not be in the past");
        }
        if (request.getCapacity() == null || request.getCapacity() <= 0) {
            throw new BadRequestException("capacity must be greater than 0");
        }
        if (request.getStatus() != null && !EVENT_STATUSES.contains(request.getStatus().toUpperCase())) {
            throw new BadRequestException("Invalid event status");
        }
    }

    private Event toEvent(EventRequest request) {
        Event event = new Event();
        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription());
        event.setCategoryId(request.getCategoryId());
        event.setEventDate(request.getEventDate());
        event.setCapacity(request.getCapacity());
        event.setStatus(request.getStatus() == null || request.getStatus().isBlank()
                ? EventStatus.ACTIVE
                : EventStatus.valueOf(request.getStatus().toUpperCase()));
        return event;
    }
}
