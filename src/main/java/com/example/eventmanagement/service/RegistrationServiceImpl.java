package com.example.eventmanagement.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.dto.RegistrationRequest;
import com.example.eventmanagement.dto.RegistrationResponse;
import com.example.eventmanagement.exception.BadRequestException;
import com.example.eventmanagement.exception.ConflictException;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.exception.NotFoundException;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.model.EventStatus;
import com.example.eventmanagement.model.RegistrationStatus;
import com.example.eventmanagement.repository.EventRepository;
import com.example.eventmanagement.repository.JdbcEventRepository;
import com.example.eventmanagement.repository.JdbcParticipantRepository;
import com.example.eventmanagement.repository.JdbcRegistrationRepository;
import com.example.eventmanagement.repository.ParticipantRepository;
import com.example.eventmanagement.repository.RegistrationRepository;

public class RegistrationServiceImpl implements RegistrationService {

    private static final Set<String> REGISTRATION_STATUSES = java.util.Arrays.stream(RegistrationStatus.values())
            .map(Enum::name)
            .collect(java.util.stream.Collectors.toSet());

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final ParticipantRepository participantRepository;

    public RegistrationServiceImpl() {
        this(new JdbcRegistrationRepository(), new JdbcEventRepository(), new JdbcParticipantRepository());
    }

    public RegistrationServiceImpl(RegistrationRepository registrationRepository,
                                   EventRepository eventRepository,
                                   ParticipantRepository participantRepository) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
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
                registrationRepository.findByEventAndParticipant(connection, request.getEventId(), request.getParticipantId())
                        .ifPresent(existing -> {
                            throw new ConflictException("Registration already exists for this event and participant");
                        });
                if (registrationRepository.countActiveRegistrations(connection, request.getEventId()) >= event.getCapacity()) {
                    throw new ConflictException("Event capacity is full");
                }

                EventRegistration registration = toRegistration(request);
                EventRegistration saved = registrationRepository.save(connection, registration);
                connection.commit();
                return registrationRepository.findResponseById(saved.getId())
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
                connection.commit();
                return registrationRepository.findResponseById(updated.getId())
                        .orElseGet(() -> DtoMapper.toRegistrationResponse(updated));
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check in participant", e);
        }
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
