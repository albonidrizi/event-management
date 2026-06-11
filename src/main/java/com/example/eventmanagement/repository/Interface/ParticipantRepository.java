package com.example.eventmanagement.repository.Interface;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.model.Participant;

public interface ParticipantRepository {

    List<Participant> findAll();

    Optional<Participant> findById(Long id);

    Optional<Participant> findById(Connection connection, Long id);

    Optional<Participant> findByEmail(String email);

    Participant save(Participant participant);

    Participant update(Long id, Participant participant);

    boolean softDeleteById(Long id);

    boolean hasRegistrations(Long participantId);
}
