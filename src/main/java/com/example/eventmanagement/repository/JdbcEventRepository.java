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
import com.example.eventmanagement.dto.AvailableEventResponse;
import com.example.eventmanagement.dto.EventParticipantResponse;
import com.example.eventmanagement.dto.RegistrationSummaryResponse;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.model.Event;

public class JdbcEventRepository implements EventRepository {

    private static final String EVENT_SELECT = "SELECT e.id, e.title, e.description, e.category_id, c.name AS category_name, "
            + "e.event_date, e.capacity, e.status, e.is_active, e.created_at, e.updated_at "
            + "FROM `event` e JOIN event_category c ON e.category_id = c.id ";

    @Override
    public List<Event> findAll(String status, Long categoryId) {
        StringBuilder sql = new StringBuilder(EVENT_SELECT)
                .append("WHERE e.is_active = TRUE ");
        List<Object> params = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            sql.append("AND e.status = ? ");
            params.add(status);
        }
        if (categoryId != null) {
            sql.append("AND e.category_id = ? ");
            params.add(categoryId);
        }
        sql.append("ORDER BY e.event_date");

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Event> events = new ArrayList<>();
                while (resultSet.next()) {
                    events.add(JdbcMapper.mapEvent(resultSet));
                }
                return events;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load events", e);
        }
    }

    @Override
    public Optional<Event> findById(Long id) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load event", e);
        }
    }

    @Override
    public Optional<Event> findById(Connection connection, Long id) {
        String sql = EVENT_SELECT + "WHERE e.id = ? AND e.is_active = TRUE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapEvent(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load event", e);
        }
    }

    @Override
    public Event save(Event event) {
        String sql = "INSERT INTO `event` (title, description, category_id, event_date, capacity, status, is_active, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, TRUE, ?, NULL)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            event.setCreatedAt(LocalDateTime.now());
            fillStatement(statement, event, true);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setId(keys.getLong(1));
                }
            }
            event.setActive(true);
            return event;
        } catch (SQLException e) {
            throw new DatabaseException("Could not save event", e);
        }
    }

    @Override
    public Event update(Long id, Event event) {
        String sql = "UPDATE `event` SET title = ?, description = ?, category_id = ?, event_date = ?, capacity = ?, status = ?, updated_at = ? "
                + "WHERE id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            event.setUpdatedAt(LocalDateTime.now());
            fillStatement(statement, event, false);
            statement.setLong(8, id);
            if (statement.executeUpdate() == 0) {
                return null;
            }
            event.setId(id);
            event.setActive(true);
            return event;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update event", e);
        }
    }

    @Override
    public boolean softDeleteById(Long id) {
        String sql = "UPDATE `event` SET is_active = FALSE, updated_at = ? WHERE id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, JdbcMapper.toTimestamp(LocalDateTime.now()));
            statement.setLong(2, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete event", e);
        }
    }

    @Override
    public boolean hasActiveRegistrations(Long eventId) {
        String sql = "SELECT COUNT(*) FROM event_registration WHERE event_id = ? AND status IN ('REGISTERED', 'ATTENDED')";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check event usage", e);
        }
    }

    @Override
    public List<EventParticipantResponse> findParticipantsByEventId(Long eventId) {
        String sql = "SELECT p.id AS participant_id, p.full_name, p.email, p.phone, r.status AS registration_status "
                + "FROM event_registration r JOIN participant p ON r.participant_id = p.id "
                + "WHERE r.event_id = ? AND r.status <> 'CANCELLED' AND p.is_active = TRUE "
                + "ORDER BY p.full_name";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<EventParticipantResponse> participants = new ArrayList<>();
                while (resultSet.next()) {
                    participants.add(JdbcMapper.mapEventParticipant(resultSet));
                }
                return participants;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load event participants", e);
        }
    }

    @Override
    public List<AvailableEventResponse> findAvailableEvents() {
        String sql = "SELECT e.id, e.title, c.name AS category_name, e.event_date, e.capacity, "
                + "COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0) AS registered, "
                + "(e.capacity - COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0)) AS remaining "
                + "FROM `event` e JOIN event_category c ON e.category_id = c.id "
                + "LEFT JOIN event_registration r ON e.id = r.event_id "
                + "WHERE e.is_active = TRUE AND e.status = 'ACTIVE' "
                + "GROUP BY e.id, e.title, c.name, e.event_date, e.capacity "
                + "HAVING remaining > 0 ORDER BY e.event_date";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<AvailableEventResponse> events = new ArrayList<>();
            while (resultSet.next()) {
                events.add(JdbcMapper.mapAvailableEvent(resultSet));
            }
            return events;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load available events", e);
        }
    }

    @Override
    public RegistrationSummaryResponse getRegistrationSummary(Long eventId) {
        String sql = "SELECT e.id AS event_id, e.title AS event_title, e.capacity, "
                + "COUNT(r.id) AS total_registrations, "
                + "COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0) AS registered, "
                + "COALESCE(SUM(CASE WHEN r.status = 'ATTENDED' THEN 1 ELSE 0 END), 0) AS attended, "
                + "COALESCE(SUM(CASE WHEN r.status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelled, "
                + "(e.capacity - COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0)) AS remaining, "
                + "COALESCE(AVG(CASE WHEN r.status = 'ATTENDED' THEN 1 ELSE 0 END), 0) AS attendance_rate "
                + "FROM `event` e LEFT JOIN event_registration r ON e.id = r.event_id "
                + "WHERE e.id = ? AND e.is_active = TRUE "
                + "GROUP BY e.id, e.title, e.capacity";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, eventId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? JdbcMapper.mapRegistrationSummary(resultSet) : null;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load registration summary", e);
        }
    }

    private void fillStatement(PreparedStatement statement, Event event, boolean insert) throws SQLException {
        statement.setString(1, event.getTitle());
        statement.setString(2, event.getDescription());
        statement.setLong(3, event.getCategoryId());
        statement.setTimestamp(4, JdbcMapper.toTimestamp(event.getEventDate()));
        statement.setInt(5, event.getCapacity());
        statement.setString(6, event.getStatus().name());
        statement.setTimestamp(7, JdbcMapper.toTimestamp(insert ? event.getCreatedAt() : event.getUpdatedAt()));
    }
}
