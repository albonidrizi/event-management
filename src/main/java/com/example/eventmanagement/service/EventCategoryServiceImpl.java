package com.example.eventmanagement.service;

import java.util.List;
import java.util.stream.Collectors;

import com.example.eventmanagement.dto.request.EventCategoryRequest;
import com.example.eventmanagement.dto.response.EventCategoryResponse;
import com.example.eventmanagement.exception.BadRequestException;
import com.example.eventmanagement.exception.ConflictException;
import com.example.eventmanagement.exception.NotFoundException;
import com.example.eventmanagement.model.EventCategory;
import com.example.eventmanagement.repository.Interface.EventCategoryRepository;
import com.example.eventmanagement.repository.JdbcEventCategoryRepository;
import com.example.eventmanagement.service.Interface.EventCategoryService;

public class EventCategoryServiceImpl implements EventCategoryService {

    private final EventCategoryRepository categoryRepository;

    public EventCategoryServiceImpl() {
        this(new JdbcEventCategoryRepository());
    }
    public EventCategoryServiceImpl(EventCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public List<EventCategoryResponse> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(DtoMapper::toCategoryResponse)
                .collect(Collectors.toList());
    }

    @Override
    public EventCategoryResponse getCategoryById(Long id) {
        EventCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));
        return DtoMapper.toCategoryResponse(category);
    }

    @Override
    public EventCategoryResponse createCategory(EventCategoryRequest request) {
        validate(request);
        String name = request.getName().trim();
        categoryRepository.findByName(name).ifPresent(category -> {
            throw new ConflictException("Category name already exists");
        });

        EventCategory category = new EventCategory();
        category.setName(name);
        EventCategory saved = categoryRepository.save(category);
        return getCategoryById(saved.getId());
    }

    @Override
    public EventCategoryResponse updateCategory(Long id, EventCategoryRequest request) {
        validate(request);
        categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        String name = request.getName().trim();
        categoryRepository.findByName(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Category name already exists");
            }
        });

        EventCategory category = new EventCategory();
        category.setName(name);
        if (categoryRepository.update(id, category) == null) {
            throw new NotFoundException("Category not found");
        }
        return getCategoryById(id);
    }

    @Override
    public void deleteCategory(Long id) {
        categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        if (categoryRepository.hasActiveEvents(id)) {
            throw new ConflictException("Category has active events and cannot be deleted");
        }
        if (!categoryRepository.softDeleteById(id)) {
            throw new NotFoundException("Category not found");
        }
    }

    private void validate(EventCategoryRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BadRequestException("Category name is required");
        }
    }

}
