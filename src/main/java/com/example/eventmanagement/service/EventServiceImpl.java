package com.example.eventmanagement.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.dto.request.xxBulkRegistrationRequest;
import com.example.eventmanagement.dto.response.AvailableEventResponse;
import com.example.eventmanagement.dto.response.EventParticipantResponse;
import com.example.eventmanagement.dto.request.EventRequest;
import com.example.eventmanagement.dto.response.EventResponse;
import com.example.eventmanagement.dto.response.xxPageResponse;
import com.example.eventmanagement.dto.request.RegisterParticipantRequest;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.RegistrationSummaryResponse;
import com.example.eventmanagement.exception.BadRequestException;
import com.example.eventmanagement.exception.ConflictException;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.exception.NotFoundException;
import com.example.eventmanagement.model.Event;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.model.EventStatus;
import com.example.eventmanagement.model.RegistrationStatus;
import com.example.eventmanagement.repository.Interface.EventCategoryRepository;
import com.example.eventmanagement.repository.Interface.EventRepository;
import com.example.eventmanagement.repository.JdbcEventCategoryRepository;
import com.example.eventmanagement.repository.JdbcEventRepository;
import com.example.eventmanagement.repository.JdbcParticipantRepository;
import com.example.eventmanagement.repository.JdbcRegistrationRepository;
import com.example.eventmanagement.repository.xxJdbcAuditLogRepository;
import com.example.eventmanagement.repository.Interface.AuditLogRepository;
import com.example.eventmanagement.repository.Interface.ParticipantRepository;
import com.example.eventmanagement.repository.Interface.RegistrationRepository;
import com.example.eventmanagement.service.Interface.EventService;

public class EventServiceImpl implements EventService {

    private static final Set<String> EVENT_STATUSES = Arrays.stream(EventStatus.values())
            .map(Enum::name)
            .collect(Collectors.toSet());

    private final EventRepository eventRepository;
    private final EventCategoryRepository categoryRepository;
    private final ParticipantRepository participantRepository;
    private final RegistrationRepository registrationRepository;
    private final AuditLogRepository auditLogRepository;

    public EventServiceImpl() {
        this(new JdbcEventRepository(), new JdbcEventCategoryRepository(),
                new JdbcParticipantRepository(), new JdbcRegistrationRepository(), new xxJdbcAuditLogRepository());
    }
    public EventServiceImpl(EventRepository eventRepository,
                            EventCategoryRepository categoryRepository,
                            ParticipantRepository participantRepository,
                            RegistrationRepository registrationRepository,
                            AuditLogRepository auditLogRepository) {
        this.eventRepository = eventRepository;
        this.categoryRepository = categoryRepository;
        this.participantRepository = participantRepository;
        this.registrationRepository = registrationRepository;
        this.auditLogRepository = auditLogRepository;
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




//    LOGICAL ENDPOINTS + BUSINESS DESIGN
    @Override
    public RegistrationResponse registerParticipant(Long eventId, RegisterParticipantRequest request) {
        if (request == null || request.getParticipantId() == null) {
            throw new BadRequestException("participantId is required");
        }

        try (Connection connection = DatabaseConfig.getConnection()) {
            // Ndryshimet ruhen vetem pasi te perfundojne me sukses te gjithe hapat.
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

                EventRegistration existingRegistration = registrationRepository
                        .findByEventAndParticipant(connection, eventId, request.getParticipantId())
                        .orElse(null);
                if (existingRegistration != null && (existingRegistration.getStatus() == RegistrationStatus.REGISTERED
                        || existingRegistration.getStatus() == RegistrationStatus.ATTENDED)) {
                    throw new ConflictException("Participant is already registered for this event");
                }

                Long registered = registrationRepository.countActiveRegistrations(connection, eventId);
                if (registered >= event.getCapacity()) {
                    throw new ConflictException("Event capacity is full");
                }

                EventRegistration saved;
                if (existingRegistration != null && existingRegistration.getStatus() == RegistrationStatus.CANCELLED) {
                    saved = registrationRepository.updateStatus(connection, existingRegistration.getId(), RegistrationStatus.REGISTERED.name());
                    registrationRepository.addStatusHistory(connection, existingRegistration.getId(),
                            RegistrationStatus.CANCELLED.name(), RegistrationStatus.REGISTERED.name());
                    auditLogRepository.save(connection, "event_registration", existingRegistration.getId(), "RE_REGISTER",
                            "Cancelled registration reactivated for event " + eventId, "system");
                } else {
                    EventRegistration registration = new EventRegistration();
                    registration.setEventId(eventId);
                    registration.setParticipantId(request.getParticipantId());
                    registration.setStatus(RegistrationStatus.REGISTERED);
                    saved = registrationRepository.save(connection, registration);
                    registrationRepository.addStatusHistory(connection, saved.getId(), null, RegistrationStatus.REGISTERED.name());
                    auditLogRepository.save(connection, "event_registration", saved.getId(), "REGISTER",
                            "Participant registered for event " + eventId, "system");
                }
                // Konfirmon ndryshimet ne databaze.
                connection.commit();
                return registrationRepository.findResponseById(connection, saved.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(saved));
            } catch (RuntimeException e) {
                // Anulon ndryshimet nese nje nga hapat deshton.
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not register participant", e);
        }
    }

    // Anulon regjistrimin e participantit duke perdorur transaction.
    // Nuk lejon anulim pas check-in ose anulim te perseritur.
    @Override
    public RegistrationResponse cancelRegistration(Long eventId, RegisterParticipantRequest request) {
        if (request == null || request.getParticipantId() == null) {
            throw new BadRequestException("participantId is required");
        }

        try (Connection connection = DatabaseConfig.getConnection()) {
            // Fillon transaction manual per operacionin me disa hapa.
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
                registrationRepository.addStatusHistory(connection, registration.getId(), registration.getStatus().name(), RegistrationStatus.CANCELLED.name());
                auditLogRepository.save(connection, "event_registration", registration.getId(), "CANCEL_REGISTRATION", "Registration cancelled for event " + eventId, "system");
                // Konfirmon statusin e ri vetem pasi te kalojne te gjitha kontrollet.
                connection.commit();
                return registrationRepository.findResponseById(connection, updated.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(updated));
            } catch (RuntimeException e) {
                // Anulon update-in nese ndodh gabim.
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not cancel registration", e);
        }
    }

    // Merr participantet e regjistruar ne event.
    // Repository perdor JOIN per te marre te dhenat e participanteve.
    @Override
    public List<EventParticipantResponse> getEventParticipants(Long eventId) {
        eventRepository.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found"));
        return eventRepository.findParticipantsByEventId(eventId);
    }


    // Merr eventet aktive qe kane vende te lira.
    // Repository llogarit remaining capacity me SQL aggregation.
    @Override
    public List<AvailableEventResponse> getAvailableEvents() {
        return eventRepository.findAvailableEvents();
    }

    // Kthen statistikat e regjistrimeve per eventin.
    // Repository perdor COUNT, SUM, AVG dhe GROUP BY.
    @Override
    public RegistrationSummaryResponse getRegistrationSummary(Long eventId) {
        eventRepository.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found"));
        RegistrationSummaryResponse summary = eventRepository.getRegistrationSummary(eventId);
        if (summary == null) {
            throw new NotFoundException("Event not found");
        }
        return summary;
    }



//     ROOM FOR EXTENSIONS
    @Override
    public xxPageResponse<EventResponse> searchEvents(String search, String status, Long categoryId, int page, int size) {
        if (page < 1) {
            throw new BadRequestException("page must be greater than 0");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("size must be between 1 and 100");
        }
        if (status != null && !status.isBlank() && !EVENT_STATUSES.contains(status.toUpperCase())) {
            throw new BadRequestException("Invalid event status filter");
        }
        String normalizedStatus = status == null || status.isBlank() ? null : status.toUpperCase();
        int offset = (page - 1) * size;
        List<EventResponse> items = eventRepository.search(search, normalizedStatus, categoryId, size, offset)
                .stream()
                .map(DtoMapper::toEventResponse)
                .collect(Collectors.toList());
        long total = eventRepository.countSearch(search, normalizedStatus, categoryId);
        return new xxPageResponse<>(items, page, size, total);
    }

    @Override
    public List<RegistrationResponse> registerParticipantsBulk(Long eventId, xxBulkRegistrationRequest request) {
        if (request == null || request.getParticipantIds() == null || request.getParticipantIds().isEmpty()) {
            throw new BadRequestException("participantIds are required");
        }

        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Event event = eventRepository.findById(connection, eventId)
                        .orElseThrow(() -> new NotFoundException("Event not found"));
                if (event.getStatus() != EventStatus.ACTIVE) {
                    throw new ConflictException("Only ACTIVE events accept registrations");
                }
                if (event.getEventDate().isBefore(LocalDateTime.now())) {
                    throw new ConflictException("Cannot register for past events");
                }

                Long registered = registrationRepository.countActiveRegistrations(connection, eventId);
                if (registered + request.getParticipantIds().size() > event.getCapacity()) {
                    throw new ConflictException("Not enough remaining capacity for bulk registration");
                }

// Nga ketu tregoja
                List<RegistrationResponse> responses = new ArrayList<>();
                Set<Long> uniqueParticipantIds = request.getParticipantIds().stream().collect(Collectors.toSet());
                if (uniqueParticipantIds.size() != request.getParticipantIds().size()) {
                    throw new ConflictException("participantIds must not contain duplicates");
                }

                for (Long participantId : request.getParticipantIds()) {
                    if (participantId == null) {
                        throw new BadRequestException("participantIds must not contain null values");
                    }
                    participantRepository.findById(connection, participantId)
                            .orElseThrow(() -> new NotFoundException("Participant not found: " + participantId));
                    EventRegistration existingRegistration = registrationRepository
                            .findByEventAndParticipant(connection, eventId, participantId)
                            .orElse(null);
                    if (existingRegistration != null && (existingRegistration.getStatus() == RegistrationStatus.REGISTERED
                            || existingRegistration.getStatus() == RegistrationStatus.ATTENDED)) {
                        throw new ConflictException("Participant is already registered for this event: " + participantId);
                    }

                    EventRegistration saved;
                    if (existingRegistration != null && existingRegistration.getStatus() == RegistrationStatus.CANCELLED) {
                        saved = registrationRepository.updateStatus(connection, existingRegistration.getId(), RegistrationStatus.REGISTERED.name());
                        registrationRepository.addStatusHistory(connection, existingRegistration.getId(),
                                RegistrationStatus.CANCELLED.name(), RegistrationStatus.REGISTERED.name());

                        auditLogRepository.save(connection, "event_registration", existingRegistration.getId(), "BULK_RE_REGISTER",
                                "Cancelled registration reactivated in bulk for event " + eventId, "system");
                    } else {
                        EventRegistration registration = new EventRegistration();
                        registration.setEventId(eventId);
                        registration.setParticipantId(participantId);
                        registration.setStatus(RegistrationStatus.REGISTERED);
                        saved = registrationRepository.save(connection, registration);

                        registrationRepository.addStatusHistory(connection, saved.getId(), null, RegistrationStatus.REGISTERED.name());
                        auditLogRepository.save(connection, "event_registration", saved.getId(), "BULK_REGISTER",
                                "Participant registered in bulk for event " + eventId, "system");
                    }
                    responses.add(registrationRepository.findResponseById(connection, saved.getId())
                            .orElseGet(() -> DtoMapper.toRegistrationResponse(saved)));
                }

                connection.commit();
                return responses;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not bulk register participants", e);
        }
    }

    @Override
    public String exportEventParticipantsCsv(Long eventId) {
        eventRepository.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found"));
        return eventRepository.exportParticipantsCsv(eventId);
    }


    // Validon fushat dhe rregullat kryesore para create ose update te eventit.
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

    // Konverton EventRequest DTO ne Event model para ruajtjes ne databaze.
    // Nese statusi mungon, perdor ACTIVE si vlere default.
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
