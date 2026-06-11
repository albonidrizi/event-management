package com.example.eventmanagement.resource;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import com.example.eventmanagement.dto.response.AvailableEventResponse;
import com.example.eventmanagement.dto.request.xxBulkRegistrationRequest;
import com.example.eventmanagement.dto.response.EventParticipantResponse;
import com.example.eventmanagement.dto.request.EventRequest;
import com.example.eventmanagement.dto.response.EventResponse;
import com.example.eventmanagement.dto.response.xxPageResponse;
import com.example.eventmanagement.dto.request.RegisterParticipantRequest;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.RegistrationSummaryResponse;
import com.example.eventmanagement.service.Interface.EventService;
import com.example.eventmanagement.service.EventServiceImpl;

// Përcakton URL path për këtë Resource.
@Path("/events")
// Tregon që kjo klasë kthen përgjigje në format JSON.
@Produces(MediaType.APPLICATION_JSON)
// Tregon që kjo klasë pranon të dhëna hyrëse në format JSON.
@Consumes(MediaType.APPLICATION_JSON)
public class EventResource {

    private final EventService eventService = new EventServiceImpl();

    @GET
    @Path("/health")
    public Map<String, String> health() {
        return Collections.singletonMap("status", "API is running");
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


    // LOGICAL ENDPOINTS + BUSINESS DESIGN

    /**
     * Regjistron një participant në një event.
     *
     * Në Postman:
     * POST /api/events/{id}/register
     *
     * Shembull body:
     * {
     *   "participantId": 1
     * }
     *
     * Service kontrollon eventin, participantin, statusin,
     * datën, regjistrimet duplicate dhe kapacitetin.
     *
     * @param eventId ID e eventit
     * @param request request që përmban participantId
     * @return regjistrimi i krijuar
     */
    @POST
    @Path("/{id}/register")
    public RegistrationResponse registerParticipant(@PathParam("id") Long eventId, RegisterParticipantRequest request) {
        return eventService.registerParticipant(eventId, request);
    }

    /**
     * Anulon regjistrimin e një participant-i në event.
     *
     * Në Postman:
     * POST /api/events/{id}/cancel-registration
     *
     * Shembull body:
     * {
     *   "participantId": 1
     * }
     *
     * Statusi ndryshohet nga REGISTERED në CANCELLED.
     * Regjistrimi ATTENDED ose tashmë CANCELLED nuk mund të anulohet.
     *
     * @param eventId ID e eventit
     * @param request request që përmban participantId
     * @return regjistrimi me status CANCELLED
     */
    @POST
    @Path("/{id}/cancel-registration")
    public RegistrationResponse cancelRegistration(@PathParam("id") Long eventId, RegisterParticipantRequest request) {
        return eventService.cancelRegistration(eventId, request);
    }

    /**
     * Merr participantët e regjistruar në një event.
     *
     * Në Postman:
     * GET /api/events/{id}/participants
     *
     * Repository përdor JOIN mes event_registration dhe participant.
     * Regjistrimet CANCELLED nuk përfshihen.
     *
     * @param eventId ID e eventit
     * @return lista e participantëve të eventit
     */
    @GET
    @Path("/{id}/participants")
    public List<EventParticipantResponse> getEventParticipants(@PathParam("id") Long eventId) {
        return eventService.getEventParticipants(eventId);
    }

    /**
     * Merr të gjitha eventet aktive që kanë vende të lira.
     *
     * Në Postman:
     * GET /api/events/available
     *
     * Repository llogarit numrin e regjistrimeve dhe vendet e mbetura
     * duke përdorur JOIN, SUM, GROUP BY dhe HAVING.
     *
     * @return lista e eventeve të disponueshme
     */
    @GET
    @Path("/available")
    public List<AvailableEventResponse> getAvailableEvents() {
        return eventService.getAvailableEvents();
    }

    /**
     * Kthen statistikat e regjistrimeve për një event.
     *
     * Në Postman:
     * GET /api/events/{id}/registration-summary
     *
     * Kthen capacity, totalRegistrations, registered, attended,
     * cancelled, remaining dhe attendanceRate.
     *
     * Repository përdor COUNT, SUM, AVG dhe GROUP BY.
     *
     * @param eventId ID e eventit
     * @return përmbledhja e regjistrimeve
     */
    @GET
    @Path("/{id}/registration-summary")
    public RegistrationSummaryResponse getRegistrationSummary(@PathParam("id") Long eventId) {
        return eventService.getRegistrationSummary(eventId);
    }





//    ROOM FOR EXTENSIONS
    /**
     *
     * Kërkon dhe filtron eventet duke përdorur pagination.
     *
     * Në Postman:
     * GET /api/events/search?search=java&status=ACTIVE
     *     &categoryId=1&page=1&size=10
     *
     * Të gjithë query parameters janë opsionalë.
     * page ka vlerë default 1, ndërsa size ka vlerë default 10.
     *
     * @param search teksti që kërkohet në titull ose përshkrim
     * @param status statusi i eventit
     * @param categoryId ID e kategorisë
     * @param page numri i faqes
     * @param size numri maksimal i eventeve në faqe
     * @return faqja me eventet dhe informacionin e pagination
     */
//     2. searchEvents() — Pagination and Search
//    @PathParam mer vlerën nga URL path
//    @QueryParam mer vlerën nga query string pas ?
    @GET
    @Path("/search")
    public xxPageResponse<EventResponse> searchEvents(@QueryParam("search") String search,
                                                      @QueryParam("status") String status,
                                                      @QueryParam("categoryId") Long categoryId,
                                                      @QueryParam("page") @DefaultValue("1") int page,
                                                      @QueryParam("size") @DefaultValue("10") int size) {
        return eventService.searchEvents(search, status, categoryId, page, size);
    }

    /**
     * Eksporton participantët e një eventi në format CSV.
     *
     * Në Postman:
     * GET /api/events/{id}/participants/export
     *
     * Endpoint kthen content type text/csv dhe Content-Disposition
     * header, që klienti ta shkarkojë përgjigjen si file.
     *
     * Emri i file-it do të jetë:
     * event-{id}-participants.csv
     *
     * @param eventId ID e eventit
     * @return HTTP response që përmban CSV file
     */
//    4. exportEventParticipants() — CSV Export
    @GET
    @Path("/{id}/participants/export")
    @Produces("text/csv")
    public Response exportEventParticipants(@PathParam("id") Long eventId) {
        String csv = eventService.exportEventParticipantsCsv(eventId);
        return Response.ok(csv)
                .header("Content-Disposition", "attachment; filename=\"event-" + eventId + "-participants.csv\"")
                .build();
    }


    /**
     * Regjistron shumë participantë në një event me një request.
     *
     * Në Postman:
     * POST /api/events/{id}/register-bulk
     *
     * Shembull body:
     * {
     *   "participantIds": [1, 2, 3]
     * }
     *
     * Operacioni përdor transaction.
     * Ose regjistrohen të gjithë participantët, ose bëhet rollback
     * dhe nuk regjistrohet asnjëri nëse ndodh gabim.
     *
     * @param eventId ID e eventit
     * @param request request që përmban listën participantIds
     * @return lista e regjistrimeve të krijuara
     */
//    5. registerParticipantsBulk() — Bulk Operation
    @POST
    @Path("/{id}/register-bulk")
    public List<RegistrationResponse> registerParticipantsBulk(@PathParam("id") Long eventId, xxBulkRegistrationRequest request) {
        return eventService.registerParticipantsBulk(eventId, request);
    }

}