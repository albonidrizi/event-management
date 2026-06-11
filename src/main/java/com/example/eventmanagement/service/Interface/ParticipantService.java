package com.example.eventmanagement.service.Interface;

import java.util.List;

import com.example.eventmanagement.dto.request.ParticipantRequest;
import com.example.eventmanagement.dto.response.ParticipantResponse;

public interface ParticipantService {

    List<ParticipantResponse> getAllParticipants();

    ParticipantResponse getParticipantById(Long id);

    ParticipantResponse createParticipant(ParticipantRequest request);

    ParticipantResponse updateParticipant(Long id, ParticipantRequest request);

    void deleteParticipant(Long id);
}
