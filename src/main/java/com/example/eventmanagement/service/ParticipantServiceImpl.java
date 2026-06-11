package com.example.eventmanagement.service;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.example.eventmanagement.dto.request.ParticipantRequest;
import com.example.eventmanagement.dto.response.ParticipantResponse;
import com.example.eventmanagement.exception.BadRequestException;
import com.example.eventmanagement.exception.ConflictException;
import com.example.eventmanagement.exception.NotFoundException;
import com.example.eventmanagement.model.Participant;
import com.example.eventmanagement.repository.JdbcParticipantRepository;
import com.example.eventmanagement.repository.Interface.ParticipantRepository;
import com.example.eventmanagement.service.Interface.ParticipantService;

public class ParticipantServiceImpl implements ParticipantService {

    private static final Pattern SIMPLE_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final ParticipantRepository participantRepository;

    public ParticipantServiceImpl() {
        this(new JdbcParticipantRepository());
    }

    public ParticipantServiceImpl(ParticipantRepository participantRepository) {
        this.participantRepository = participantRepository;
    }

    @Override
    public List<ParticipantResponse> getAllParticipants() {
        return participantRepository.findAll().stream()
                .map(DtoMapper::toParticipantResponse)
                .collect(Collectors.toList());
    }

    @Override
    public ParticipantResponse getParticipantById(Long id) {
        Participant participant = participantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Participant not found"));
        return DtoMapper.toParticipantResponse(participant);
    }

    @Override
    public ParticipantResponse createParticipant(ParticipantRequest request) {
        validate(request);
        String email = request.getEmail().trim().toLowerCase();
        participantRepository.findByEmail(email).ifPresent(participant -> {
            throw new ConflictException("Participant email already exists");
        });

        Participant participant = toParticipant(request);
        participant.setEmail(email);
        Participant saved = participantRepository.save(participant);
        return getParticipantById(saved.getId());
    }

    @Override
    public ParticipantResponse updateParticipant(Long id, ParticipantRequest request) {
        validate(request);
        participantRepository.findById(id).orElseThrow(() -> new NotFoundException("Participant not found"));
        String email = request.getEmail().trim().toLowerCase();
        participantRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Participant email already exists");
            }
        });

        Participant participant = toParticipant(request);
        participant.setEmail(email);
        if (participantRepository.update(id, participant) == null) {
            throw new NotFoundException("Participant not found");
        }
        return getParticipantById(id);
    }

    @Override
    public void deleteParticipant(Long id) {
        participantRepository.findById(id).orElseThrow(() -> new NotFoundException("Participant not found"));
        if (participantRepository.hasRegistrations(id)) {
            throw new ConflictException("Participant has active registrations and cannot be deleted");
        }
        if (!participantRepository.softDeleteById(id)) {
            throw new NotFoundException("Participant not found");
        }
    }


    private void validate(ParticipantRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.getFullName() == null || request.getFullName().isBlank()) {
            throw new BadRequestException("Full name is required");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new BadRequestException("Email is required");
        }
        if (!SIMPLE_EMAIL.matcher(request.getEmail().trim()).matches()) {
            throw new BadRequestException("Email format is invalid");
        }
    }

    private Participant toParticipant(ParticipantRequest request) {
        Participant participant = new Participant();
        participant.setFullName(request.getFullName().trim());
        participant.setEmail(request.getEmail().trim());
        participant.setPhone(request.getPhone());
        return participant;
    }
}
