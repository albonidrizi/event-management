package com.example.eventmanagement.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.dto.request.RegistrationRequest;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.xxRegistrationStatusHistoryResponse;
import com.example.eventmanagement.exception.BadRequestException;
import com.example.eventmanagement.exception.ConflictException;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.exception.NotFoundException;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.model.EventStatus;
import com.example.eventmanagement.model.RegistrationStatus;
import com.example.eventmanagement.repository.Interface.EventRepository;
import com.example.eventmanagement.repository.Interface.AuditLogRepository;
import com.example.eventmanagement.repository.xxJdbcAuditLogRepository;
import com.example.eventmanagement.repository.JdbcEventRepository;
import com.example.eventmanagement.repository.JdbcParticipantRepository;
import com.example.eventmanagement.repository.JdbcRegistrationRepository;
import com.example.eventmanagement.repository.Interface.ParticipantRepository;
import com.example.eventmanagement.repository.Interface.RegistrationRepository;
import com.example.eventmanagement.service.Interface.RegistrationService;

public class RegistrationServiceImpl implements RegistrationService {

    private static final Set<String> REGISTRATION_STATUSES = Arrays.stream(RegistrationStatus.values())
            .map(Enum::name)
            .collect(java.util.stream.Collectors.toSet());

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final ParticipantRepository participantRepository;
    private final AuditLogRepository auditLogRepository;

    public RegistrationServiceImpl() {
        this(new JdbcRegistrationRepository(), new JdbcEventRepository(), new JdbcParticipantRepository(), new xxJdbcAuditLogRepository());
    }

    public RegistrationServiceImpl(RegistrationRepository registrationRepository,
                                   EventRepository eventRepository,
                                   ParticipantRepository participantRepository,
                                   AuditLogRepository auditLogRepository) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public List<RegistrationResponse> getAllRegistrations() {
        return registrationRepository.findAll();
    }

    @Override
    public RegistrationResponse getRegistrationById(Long id) {
        return registrationRepository.findResponseById(id)
                .orElseThrow(() -> new NotFoundException("Registration not found"));
    }

    @Override
    public RegistrationResponse createRegistration(RegistrationRequest request) {
        validate(request);
        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            try {
                var event = eventRepository.findById(connection, request.getEventId())
                        .orElseThrow(() -> new NotFoundException("Event not found"));
                participantRepository.findById(connection, request.getParticipantId())
                        .orElseThrow(() -> new NotFoundException("Participant not found"));
                if (event.getStatus() != EventStatus.ACTIVE) {
                    throw new ConflictException("Only ACTIVE events accept registrations");
                }
                EventRegistration existingRegistration = registrationRepository
                        .findByEventAndParticipant(connection, request.getEventId(), request.getParticipantId())
                        .orElse(null);
                if (existingRegistration != null && (existingRegistration.getStatus() == RegistrationStatus.REGISTERED
                        || existingRegistration.getStatus() == RegistrationStatus.ATTENDED)) {
                    throw new ConflictException("Registration already exists for this event and participant");
                }
                if (registrationRepository.countActiveRegistrations(connection, request.getEventId()) >= event.getCapacity()) {
                    throw new ConflictException("Event capacity is full");
                }

                EventRegistration saved;
                if (existingRegistration != null && existingRegistration.getStatus() == RegistrationStatus.CANCELLED) {
                    saved = registrationRepository.updateStatus(connection, existingRegistration.getId(), RegistrationStatus.REGISTERED.name());
                    registrationRepository.addStatusHistory(connection, existingRegistration.getId(),
                            RegistrationStatus.CANCELLED.name(), RegistrationStatus.REGISTERED.name());
                    auditLogRepository.save(connection, "event_registration", existingRegistration.getId(), "REACTIVATE_REGISTRATION",
                            "Cancelled registration reactivated", "system");
                } else {
                    EventRegistration registration = toRegistration(request);
                    saved = registrationRepository.save(connection, registration);
                    registrationRepository.addStatusHistory(connection, saved.getId(), null, saved.getStatus().name());
                    auditLogRepository.save(connection, "event_registration", saved.getId(), "CREATE_REGISTRATION", "Registration created", "system");
                }
                connection.commit();
                return registrationRepository.findResponseById(connection, saved.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(saved));
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not create registration", e);
        }
    }

    @Override
    public RegistrationResponse updateRegistration(Long id, RegistrationRequest request) {
        validate(request);
        eventRepository.findById(request.getEventId()).orElseThrow(() -> new NotFoundException("Event not found"));
        participantRepository.findById(request.getParticipantId()).orElseThrow(() -> new NotFoundException("Participant not found"));
        EventRegistration updated = registrationRepository.update(id, toRegistration(request));
        if (updated == null) {
            throw new NotFoundException("Registration not found");
        }
        return getRegistrationById(id);
    }

    @Override
    public void deleteRegistration(Long id) {
        getRegistrationById(id);
        if (!registrationRepository.deleteById(id)) {
            throw new NotFoundException("Registration not found");
        }
    }

//  LOGICAL ENDPOINTS + BUSINESS DESIGN
    @Override
    public RegistrationResponse checkIn(Long registrationId) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            try {
                EventRegistration registration = registrationRepository.findById(connection, registrationId)
                        .orElseThrow(() -> new NotFoundException("Registration not found"));
                if (registration.getStatus() == RegistrationStatus.ATTENDED) {
                    throw new ConflictException("Participant is already checked in");
                }
                if (registration.getStatus() == RegistrationStatus.CANCELLED) {
                    throw new ConflictException("Cancelled registrations cannot be checked in");
                }
                EventRegistration updated = registrationRepository.updateStatus(connection, registrationId, RegistrationStatus.ATTENDED.name());
                registrationRepository.addStatusHistory(connection, registrationId, registration.getStatus().name(), RegistrationStatus.ATTENDED.name());
                auditLogRepository.save(connection, "event_registration", registrationId, "CHECK_IN", "Participant checked in", "system");
                connection.commit();
                return registrationRepository.findResponseById(connection, updated.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(updated));
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check in participant", e);
        }
    }

//  ROOM FOR EXTENSIONS

    @Override
    public List<xxRegistrationStatusHistoryResponse> getStatusHistory(Long registrationId) {
        getRegistrationById(registrationId);
        return registrationRepository.findStatusHistory(registrationId);
    }



    private void validate(RegistrationRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.getEventId() == null) {
            throw new BadRequestException("eventId is required");
        }
        if (request.getParticipantId() == null) {
            throw new BadRequestException("participantId is required");
        }
        if (request.getStatus() != null && !REGISTRATION_STATUSES.contains(request.getStatus().toUpperCase())) {
            throw new BadRequestException("Invalid registration status");
        }
    }

    private EventRegistration toRegistration(RegistrationRequest request) {
        EventRegistration registration = new EventRegistration();
        registration.setEventId(request.getEventId());
        registration.setParticipantId(request.getParticipantId());
        registration.setStatus(request.getStatus() == null || request.getStatus().isBlank()
                ? RegistrationStatus.REGISTERED
                : RegistrationStatus.valueOf(request.getStatus().toUpperCase()));
        return registration;
    }
}
