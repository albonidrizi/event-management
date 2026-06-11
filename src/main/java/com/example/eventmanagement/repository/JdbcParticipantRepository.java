package com.example.eventmanagement.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.model.Participant;
import com.example.eventmanagement.repository.Interface.ParticipantRepository;

public class JdbcParticipantRepository implements ParticipantRepository {

    @Override
    public List<Participant> findAll() {
        String sql = "SELECT id, full_name, email, phone, is_active, created_at, updated_at FROM participant WHERE is_active = TRUE ORDER BY full_name";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            List<Participant> participants = new ArrayList<>();
            while (resultSet.next()) {
                participants.add(JdbcMapper.mapParticipant(resultSet));
            }
            return participants;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load participants", e);
        }
    }

    @Override
    public Optional<Participant> findById(Long id) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load participant", e);
        }
    }

    @Override
    public Optional<Participant> findById(Connection connection, Long id) {
        String sql = "SELECT id, full_name, email, phone, is_active, created_at, updated_at FROM participant WHERE id = ? AND is_active = TRUE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapParticipant(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load participant", e);
        }
    }

    @Override
    public Optional<Participant> findByEmail(String email) {
        String sql = "SELECT id, full_name, email, phone, is_active, created_at, updated_at FROM participant WHERE LOWER(email) = LOWER(?) AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapParticipant(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load participant by email", e);
        }
    }

    @Override
    public Participant save(Participant participant) {
        String sql = "INSERT INTO participant (full_name, email, phone, is_active, created_at, updated_at) VALUES (?, ?, ?, TRUE, ?, NULL)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            participant.setCreatedAt(LocalDateTime.now());
            statement.setString(1, participant.getFullName());
            statement.setString(2, participant.getEmail());
            statement.setString(3, participant.getPhone());
            statement.setTimestamp(4, JdbcMapper.timestamp(participant.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    participant.setId(keys.getLong(1));
                }
            }
            participant.setActive(true);
            return participant;
        } catch (SQLException e) {
            throw new DatabaseException("Could not save participant", e);
        }
    }

    @Override
    public Participant update(Long id, Participant participant) {
        String sql = "UPDATE participant SET full_name = ?, email = ?, phone = ?, updated_at = ? WHERE id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            participant.setUpdatedAt(LocalDateTime.now());
            statement.setString(1, participant.getFullName());
            statement.setString(2, participant.getEmail());
            statement.setString(3, participant.getPhone());
            statement.setTimestamp(4, JdbcMapper.timestamp(participant.getUpdatedAt()));
            statement.setLong(5, id);
            if (statement.executeUpdate() == 0) {
                return null;
            }
            participant.setId(id);
            participant.setActive(true);
            return participant;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update participant", e);
        }
    }

    @Override
    public boolean softDeleteById(Long id) {
        String sql = "UPDATE participant SET is_active = FALSE, updated_at = ? WHERE id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, JdbcMapper.timestamp(LocalDateTime.now()));
            statement.setLong(2, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete participant", e);
        }
    }

    @Override
    public boolean hasRegistrations(Long participantId) {
        String sql = "SELECT COUNT(*) FROM event_registration WHERE participant_id = ? AND status IN ('REGISTERED', 'ATTENDED')";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, participantId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check participant usage", e);
        }
    }
}
