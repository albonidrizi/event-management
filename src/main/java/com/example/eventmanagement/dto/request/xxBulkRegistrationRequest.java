package com.example.eventmanagement.dto.request;

import java.util.List;


/**
 * Request DTO që përdoret për regjistrimin e shumë participantëve
 * në një event me vetëm një HTTP request.
 *
 * Shembull JSON:
 * {
 *   "participantIds": [1, 2, 3]
 * }
 */
public class xxBulkRegistrationRequest {

    private List<Long> participantIds;

    public List<Long> getParticipantIds() {
        return participantIds;
    }

    public void setParticipantIds(List<Long> participantIds) {
        this.participantIds = participantIds;
    }
}
