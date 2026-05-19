package com.example.eventmanagement.service;

import java.util.List;

import com.example.eventmanagement.dto.EventCategoryRequest;
import com.example.eventmanagement.dto.EventCategoryResponse;

public interface EventCategoryService {

    List<EventCategoryResponse> getAllCategories();

    EventCategoryResponse getCategoryById(Long id);

    EventCategoryResponse createCategory(EventCategoryRequest request);

    EventCategoryResponse updateCategory(Long id, EventCategoryRequest request);

    void deleteCategory(Long id);
}
