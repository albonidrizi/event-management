package com.example.eventmanagement.dto.response;

public class RegistrationSummaryResponse {

    private Long eventId;
    private String eventTitle;
    private Integer capacity;
    private Long totalRegistrations;
    private Long registered;
    private Long attended;
    private Long cancelled;
    private Long remaining;
    private Double attendanceRate;

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Long getRegistered() {
        return registered;
    }

    public Long getTotalRegistrations() {
        return totalRegistrations;
    }

    public void setTotalRegistrations(Long totalRegistrations) {
        this.totalRegistrations = totalRegistrations;
    }

    public void setRegistered(Long registered) {
        this.registered = registered;
    }

    public Long getAttended() {
        return attended;
    }

    public void setAttended(Long attended) {
        this.attended = attended;
    }

    public Long getCancelled() {
        return cancelled;
    }

    public void setCancelled(Long cancelled) {
        this.cancelled = cancelled;
    }

    public Long getRemaining() {
        return remaining;
    }

    public void setRemaining(Long remaining) {
        this.remaining = remaining;
    }

    public Double getAttendanceRate() {
        return attendanceRate;
    }

    public void setAttendanceRate(Double attendanceRate) {
        this.attendanceRate = attendanceRate;
    }
}
