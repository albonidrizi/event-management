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
import com.example.eventmanagement.model.EventCategory;
import com.example.eventmanagement.repository.Interface.EventCategoryRepository;

public class JdbcEventCategoryRepository implements EventCategoryRepository {

    @Override
    public List<EventCategory> findAll() {
        String sql = "SELECT id, name, is_active, created_at, updated_at FROM event_category WHERE is_active = TRUE ORDER BY name";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<EventCategory> categories = new ArrayList<>();
            while (resultSet.next()) {
                categories.add(JdbcMapper.mapCategory(resultSet));
            }
            return categories;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load categories", e);
        }
    }

    @Override
    public Optional<EventCategory> findById(Long id) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load category", e);
        }
    }

    @Override
    public Optional<EventCategory> findById(Connection connection, Long id) {
        String sql = "SELECT id, name, is_active, created_at, updated_at FROM event_category WHERE id = ? AND is_active = TRUE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapCategory(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load category", e);
        }
    }

    @Override
    public Optional<EventCategory> findByName(String name) {
        String sql = "SELECT id, name, is_active, created_at, updated_at FROM event_category WHERE LOWER(name) = LOWER(?) AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(JdbcMapper.mapCategory(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not load category by name", e);
        }
    }

    @Override
    public EventCategory save(EventCategory category) {
        String sql = "INSERT INTO event_category (name, is_active, created_at, updated_at) VALUES (?, TRUE, ?, NULL)";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            category.setCreatedAt(LocalDateTime.now());
            statement.setString(1, category.getName());
            statement.setTimestamp(2, JdbcMapper.timestamp(category.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    category.setId(keys.getLong(1));
                }
            }
            category.setActive(true);
            return category;
        } catch (SQLException e) {
            throw new DatabaseException("Could not save category", e);
        }
    }

    @Override
    public EventCategory update(Long id, EventCategory category) {
        String sql = "UPDATE event_category SET name = ?, updated_at = ? WHERE id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            category.setUpdatedAt(LocalDateTime.now());
            statement.setString(1, category.getName());
            statement.setTimestamp(2, JdbcMapper.timestamp(category.getUpdatedAt()));
            statement.setLong(3, id);
            if (statement.executeUpdate() == 0) {
                return null;
            }
            category.setId(id);
            category.setActive(true);
            return category;
        } catch (SQLException e) {
            throw new DatabaseException("Could not update category", e);
        }
    }

    @Override
    public boolean softDeleteById(Long id) {
        String sql = "UPDATE event_category SET is_active = FALSE, updated_at = ? WHERE id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, JdbcMapper.timestamp(LocalDateTime.now()));
            statement.setLong(2, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Could not delete category", e);
        }
    }

    @Override
    public boolean hasActiveEvents(Long categoryId) {
        String sql = "SELECT COUNT(*) FROM `event` WHERE category_id = ? AND is_active = TRUE";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, categoryId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not check category usage", e);
        }
    }
}
