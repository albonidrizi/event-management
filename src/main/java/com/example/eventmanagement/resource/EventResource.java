package com.example.eventmanagement.resource;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import com.example.eventmanagement.dto.AvailableEventResponse;
import com.example.eventmanagement.dto.EventParticipantResponse;
import com.example.eventmanagement.dto.EventRequest;
import com.example.eventmanagement.dto.EventResponse;
import com.example.eventmanagement.dto.RegisterParticipantRequest;
import com.example.eventmanagement.dto.RegistrationResponse;
import com.example.eventmanagement.dto.RegistrationSummaryResponse;
import com.example.eventmanagement.service.EventService;
import com.example.eventmanagement.service.EventServiceImpl;

@Path("/events")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EventResource {

    private final EventService eventService = new EventServiceImpl();

    @GET
    @Path("/health")
    public Map<String, String> health() {
        return Collections.singletonMap("status", "API is running");
    }

    @GET
    @Path("/available")
    public List<AvailableEventResponse> getAvailableEvents() {
        return eventService.getAvailableEvents();
    }

    @GET
    public List<EventResponse> getAllEvents(@QueryParam("status") String status,
                                            @QueryParam("categoryId") Long categoryId) {
        return eventService.getAllEvents(status, categoryId);
    }

    @GET
    @Path("/{id}")
    public EventResponse getEventById(@PathParam("id") Long id) {
        return eventService.getEventById(id);
    }

    @POST
    public Response createEvent(EventRequest request, @Context UriInfo uriInfo) {
        EventResponse response = eventService.createEvent(request);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(response.getId())).build();
        return Response.created(location).entity(response).build();
    }

    @PUT
    @Path("/{id}")
    public EventResponse updateEvent(@PathParam("id") Long id, EventRequest request) {
        return eventService.updateEvent(id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response deleteEvent(@PathParam("id") Long id) {
        eventService.deleteEvent(id);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/register")
    public RegistrationResponse registerParticipant(@PathParam("id") Long eventId, RegisterParticipantRequest request) {
        return eventService.registerParticipant(eventId, request);
    }

    @POST
    @Path("/{id}/cancel-registration")
    public RegistrationResponse cancelRegistration(@PathParam("id") Long eventId, RegisterParticipantRequest request) {
        return eventService.cancelRegistration(eventId, request);
    }

    @GET
    @Path("/{id}/participants")
    public List<EventParticipantResponse> getEventParticipants(@PathParam("id") Long eventId) {
        return eventService.getEventParticipants(eventId);
    }

    @GET
    @Path("/{id}/registration-summary")
    public RegistrationSummaryResponse getRegistrationSummary(@PathParam("id") Long eventId) {
        return eventService.getRegistrationSummary(eventId);
    }
}
