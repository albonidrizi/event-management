package com.example.eventmanagement.service;

import com.example.eventmanagement.dto.response.EventCategoryResponse;
import com.example.eventmanagement.dto.response.EventResponse;
import com.example.eventmanagement.dto.response.ParticipantResponse;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.model.Event;
import com.example.eventmanagement.model.EventCategory;
import com.example.eventmanagement.model.EventRegistration;
import com.example.eventmanagement.model.Participant;

final class DtoMapper {

    private DtoMapper() {
    }

    static EventCategoryResponse toCategoryResponse(EventCategory category) {
        EventCategoryResponse response = new EventCategoryResponse();
        response.setId(category.getId());
        response.setName(category.getName());
        response.setActive(category.getActive());
        response.setCreatedAt(category.getCreatedAt());
        response.setUpdatedAt(category.getUpdatedAt());
        return response;
    }

    static EventResponse toEventResponse(Event event) {
        EventResponse response = new EventResponse();
        response.setId(event.getId());
        response.setTitle(event.getTitle());
        response.setDescription(event.getDescription());
        response.setCategoryId(event.getCategoryId());
        response.setCategoryName(event.getCategoryName());
        response.setEventDate(event.getEventDate());
        response.setCapacity(event.getCapacity());
        response.setStatus(event.getStatus() == null ? null : event.getStatus().name());
        response.setActive(event.getActive());
        response.setCreatedAt(event.getCreatedAt());
        response.setUpdatedAt(event.getUpdatedAt());
        return response;
    }

    static ParticipantResponse toParticipantResponse(Participant participant) {
        ParticipantResponse response = new ParticipantResponse();
        response.setId(participant.getId());
        response.setFullName(participant.getFullName());
        response.setEmail(participant.getEmail());
        response.setPhone(participant.getPhone());
        response.setActive(participant.getActive());
        response.setCreatedAt(participant.getCreatedAt());
        response.setUpdatedAt(participant.getUpdatedAt());
        return response;
    }

    static RegistrationResponse toRegistrationResponse(EventRegistration registration) {
        RegistrationResponse response = new RegistrationResponse();
        response.setId(registration.getId());
        response.setEventId(registration.getEventId());
        response.setParticipantId(registration.getParticipantId());
        response.setStatus(registration.getStatus() == null ? null : registration.getStatus().name());
        response.setCreatedAt(registration.getCreatedAt());
        response.setUpdatedAt(registration.getUpdatedAt());
        return response;
    }
}