package com.example.eventmanagement.service.Interface;

import java.util.List;

import com.example.eventmanagement.dto.request.RegistrationRequest;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.RegistrationStatusHistoryResponse;

public interface RegistrationService {

    List<RegistrationResponse> getAllRegistrations();

    RegistrationResponse getRegistrationById(Long id);

    RegistrationResponse createRegistration(RegistrationRequest request);

    RegistrationResponse updateRegistration(Long id, RegistrationRequest request);

    void deleteRegistration(Long id);

    RegistrationResponse checkIn(Long registrationId);

    List<RegistrationStatusHistoryResponse> getStatusHistory(Long registrationId);
}
