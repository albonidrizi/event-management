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
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.RegistrationStatusHistoryResponse;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.repository.Interface.RegistrationRepository;

public class JdbcRegistrationRepository implements RegistrationRepository {

    private static final String REGISTRATION_SELECT = "SELECT r.id, r.event_id, r.participant_id, r.status, r.created_at, r.updated_at, "
            + "e.title AS event_title, p.full_name AS participant_name, p.email AS participant_email "
            + "FROM event_registration r JOIN `event` e ON r.event_id = e.id JOIN participant p ON r.participant_id = p.id ";

    @Override
    public List<RegistrationResponse> findAll() {
        String sql = REGISTRATION_SELECT + "ORDER BY r.created_at DESC";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<RegistrationResponse> registrations = new ArrayList<>();
            while (resultSet.next()) {
                registrations.add(JdbcMapper.mapRegistrationResponse(resultSet));
            }
            return registrations;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load registrations", e);
        }
    }

    @Override
    public Optional<RegistrationResponse> findResponseById(Long id) {
        String sql = REGISTRATION_SELECT + "WHERE r.id = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapRegistrationResponse(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load registration", e);
        }
    }

    @Override
    public Optional<RegistrationResponse> findResponseById(Connection connection, Long id) {
        String sql = REGISTRATION_SELECT + "WHERE r.id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapRegistrationResponse(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load registration", e);
        }
    }

    @Override
    public Optional<EventRegistration> findById(Connection connection, Long id) {
        String sql = "SELECT id, event_id, participant_id, status, created_at, updated_at FROM event_registration WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapRegistration(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load registration", e);
        }
    }

    @Override
    public Optional<EventRegistration> findByEventAndParticipant(Connection connection, Long eventId, Long participantId) {
        String sql = "SELECT id, event_id, participant_id, status, created_at, updated_at FROM event_registration "
                + "WHERE event_id = ? AND participant_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            statement.setLong(2, participantId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapRegistration(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load registration by event and participant", e);
        }
    }

    @Override
    public Long countActiveRegistrations(Connection connection, Long eventId) {
        String sql = "SELECT COUNT(*) FROM event_registration WHERE event_id = ? AND status = 'REGISTERED'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not count registrations", e);
        }
    }

    @Override
    public EventRegistration save(Connection connection, EventRegistration registration) {
        String sql = "INSERT INTO event_registration (event_id, participant_id, status, created_at, updated_at) VALUES (?, ?, ?, ?, NULL)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            registration.setCreatedAt(LocalDateTime.now());
            statement.setLong(1, registration.getEventId());
            statement.setLong(2, registration.getParticipantId());
            statement.setString(3, registration.getStatus().name());
            statement.setTimestamp(4, JdbcMapper.timestamp(registration.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    registration.setId(keys.getLong(1));
                }
            }
            return registration;
        } catch (SQLException e) {
            throw new DatabaseException("Could not save registration", e);
        }
    }

    @Override
    public EventRegistration save(EventRegistration registration) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            return save(connection, registration);
        } catch (SQLException e) {
            throw new DatabaseException("Could not save registration", e);
        }
    }

    @Override
    public EventRegistration updateStatus(Connection connection, Long id, String status) {
        String sql = "UPDATE event_registration SET status = ?, updated_at = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            EventRegistration registration = findById(connection, id).orElse(null);
            if (registration == null) {
                return null;
            }

            LocalDateTime now = LocalDateTime.now();
            statement.setString(1, status);
            statement.setTimestamp(2, JdbcMapper.timestamp(now));
            statement.setLong(3, id);
            statement.executeUpdate();
            registration.setStatus(com.example.eventmanagement.model.RegistrationStatus.valueOf(status));
            registration.setUpdatedAt(now);
            return registration;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update registration status", e);
        }
    }

    @Override
    public EventRegistration update(Long id, EventRegistration registration) {
        String sql = "UPDATE event_registration SET event_id = ?, participant_id = ?, status = ?, updated_at = ? WHERE id = ?";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            registration.setUpdatedAt(LocalDateTime.now());
            statement.setLong(1, registration.getEventId());
            statement.setLong(2, registration.getParticipantId());
            statement.setString(3, registration.getStatus().name());
            statement.setTimestamp(4, JdbcMapper.timestamp(registration.getUpdatedAt()));
            statement.setLong(5, id);
            if (statement.executeUpdate() == 0) {
                return null;
            }
            registration.setId(id);
            return registration;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update registration", e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        String historySql = "DELETE FROM registration_status_history WHERE registration_id = ?";
        String registrationSql = "DELETE FROM event_registration WHERE id = ?";
        try (Connection connection = DatabaseConfig.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement historyStatement = connection.prepareStatement(historySql);
                 PreparedStatement registrationStatement = connection.prepareStatement(registrationSql)) {
                historyStatement.setLong(1, id);
                historyStatement.executeUpdate();

                registrationStatement.setLong(1, id);
                boolean deleted = registrationStatement.executeUpdate() > 0;
                connection.commit();
                return deleted;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete registration", e);
        }
    }


//     ROOM FOR EXTENSIONS

    /**
     * addStatusHistory() = shkruan një ndryshim të ri statusi në databazë.
     *
     * Ruan ndryshimin e statusit të një registration-i
     * në tabelën registration_status_history.
     *
     * Metoda merr një Connection ekzistues sepse duhet të ekzekutohet
     * brenda të njëjtit transaction me ndryshimin e statusit.
     *
     * Shembull:
     * oldStatus = "REGISTERED"
     * newStatus = "ATTENDED"
     *
     * Nëse ndryshimi kryesor dështon, transaction bën rollback
     * dhe status history nuk ruhet.
     *
     * @param connection lidhja ekzistuese me databazën
     * @param registrationId ID e registration-it që ndryshoi status
     * @param oldStatus statusi para ndryshimit
     * @param newStatus statusi pas ndryshimit
     */
    @Override
    public void addStatusHistory(Connection connection, Long registrationId, String oldStatus, String newStatus) {
        String sql = "INSERT INTO registration_status_history (registration_id, old_status, new_status) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, registrationId);
            statement.setString(2, oldStatus);
            statement.setString(3, newStatus);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not save status history", e);
        }
    }

    /**
     * findStatusHistory() = lexon të gjithë historinë e statuseve për një registration.
     *
     * Merr të gjithë historinë e ndryshimeve të statusit
     * për një registration të caktuar.
     *
     * Rezultatet renditen sipas changed_at, nga ndryshimi
     * më i vjetër te ndryshimi më i ri.
     *
     * Për çdo rresht të ResultSet, JdbcMapper krijon
     * një RegistrationStatusHistoryResponse.
     *
     * Shembull rezultati:
     * REGISTERED -> ATTENDED
     *
     * @param registrationId ID e registration-it
     * @return lista me historinë e statuseve
     */
    @Override
    public List<RegistrationStatusHistoryResponse> findStatusHistory(Long registrationId) {
        String sql = "SELECT id, registration_id, old_status, new_status, changed_at "
                + "FROM registration_status_history WHERE registration_id = ? ORDER BY changed_at";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, registrationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<RegistrationStatusHistoryResponse> history = new ArrayList<>();
                while (resultSet.next()) {
                    history.add(JdbcMapper.mapStatusHistory(resultSet));
                }
                return history;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load status history", e);
        }
    }
}
