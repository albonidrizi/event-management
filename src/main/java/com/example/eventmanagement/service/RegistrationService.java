package com.example.eventmanagement.service;

import java.util.List;

import com.example.eventmanagement.dto.RegistrationRequest;
import com.example.eventmanagement.dto.RegistrationResponse;

public interface RegistrationService {

    List<RegistrationResponse> getAllRegistrations();

    RegistrationResponse getRegistrationById(Long id);

    RegistrationResponse createRegistration(RegistrationRequest request);

    RegistrationResponse updateRegistration(Long id, RegistrationRequest request);

    void deleteRegistration(Long id);

    RegistrationResponse checkIn(Long registrationId);
}
