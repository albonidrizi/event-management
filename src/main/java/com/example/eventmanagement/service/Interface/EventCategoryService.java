package com.example.eventmanagement.service.Interface;

import java.util.List;

import com.example.eventmanagement.dto.request.EventCategoryRequest;
import com.example.eventmanagement.dto.response.EventCategoryResponse;

public interface EventCategoryService {

    List<EventCategoryResponse> getAllCategories();

    EventCategoryResponse getCategoryById(Long id);

    EventCategoryResponse createCategory(EventCategoryRequest request);

    EventCategoryResponse updateCategory(Long id, EventCategoryRequest request);

    void deleteCategory(Long id);
}
