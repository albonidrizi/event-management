package com.example.eventmanagement.repository.Interface;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.model.EventCategory;

public interface EventCategoryRepository {

    List<EventCategory> findAll();

    Optional<EventCategory> findById(Long id);

    Optional<EventCategory> findById(Connection connection, Long id);

    Optional<EventCategory> findByName(String name);

    EventCategory save(EventCategory category);

    EventCategory update(Long id, EventCategory category);

    boolean softDeleteById(Long id);

    boolean hasActiveEvents(Long categoryId);
}
