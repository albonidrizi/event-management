package com.example.eventmanagement.resource;

import java.net.URI;
import java.util.List;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

import com.example.eventmanagement.dto.request.RegistrationRequest;
import com.example.eventmanagement.dto.response.RegistrationResponse;
import com.example.eventmanagement.dto.response.xxRegistrationStatusHistoryResponse;
import com.example.eventmanagement.service.Interface.RegistrationService;
import com.example.eventmanagement.service.RegistrationServiceImpl;

@Path("/registrations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RegistrationResource {

    private final RegistrationService registrationService = new RegistrationServiceImpl();

    @GET
    public List<RegistrationResponse> getAllRegistrations() {
        return registrationService.getAllRegistrations();
    }

    @GET
    @Path("/{id}")
    public RegistrationResponse getRegistrationById(@PathParam("id") Long id) {
        return registrationService.getRegistrationById(id);
    }

    @POST
    public Response createRegistration(RegistrationRequest request, @Context UriInfo uriInfo) {
        RegistrationResponse response = registrationService.createRegistration(request);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(response.getId())).build();
        return Response.created(location).entity(response).build();
    }

    @PUT
    @Path("/{id}")
    public RegistrationResponse updateRegistration(@PathParam("id") Long id, RegistrationRequest request) {
        return registrationService.updateRegistration(id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response deleteRegistration(@PathParam("id") Long id) {
        registrationService.deleteRegistration(id);
        return Response.noContent().build();
    }


    // LOGICAL ENDPOINTS + BUSINESS DESIGN

    /**
     * REST endpoint që bën check-in një participant përmes
     * ID-së së registration-it.
     *
     * Në Postman thirret me:
     * POST /api/registrations/{id}/check-in
     *
     * Shembull:
     * POST /api/registrations/1/check-in
     *
     * Vlera {id} përfaqëson registrationId, jo eventId
     * dhe jo participantId.
     *
     * Resource ia delegon operacionin RegistrationService.
     * Service kontrollon nëse:
     * - registration ekziston
     * - statusi është REGISTERED
     * - registration nuk është CANCELLED
     * - participant-i nuk ka bërë check-in më parë
     *
     * Nëse kontrollet kalojnë, statusi ndryshohet:
     * REGISTERED -> ATTENDED
     *
     * Ndryshimi ruhet gjithashtu në status history dhe audit log.
     * Operacioni përdor transaction, prandaj të gjitha ndryshimet
     * ruhen së bashku ose anulohen me rollback.
     *
     * Nëse ka sukses, kthen RegistrationResponse të përditësuar.
     * Nëse registration nuk ekziston, kthen 404 Not Found.
     * Nëse është CANCELLED ose ATTENDED, kthen 409 Conflict.
     *
     * @param id ID e registration-it që do të bëjë check-in
     * @return registration me statusin ATTENDED
     */
    @POST
    @Path("/{id}/check-in")
    public RegistrationResponse checkIn(@PathParam("id") Long id) {
        return registrationService.checkIn(id);
    }




    // ROOM FOR EXTENSIONS
    /**
     * REST endpoint që kthen historinë e ndryshimeve të statusit
     * për një registration të caktuar.
     *
     * Në Postman thirret me:
     * GET /api/registrations/{id}/status-history
     *
     * Shembull:
     * GET /api/registrations/1/status-history
     *
     * Vlera {id} merret nga URL përmes @PathParam("id")
     * dhe përfaqëson ID-në e registration-it.
     *
     * Resource nuk komunikon direkt me databazën.
     * Ai ia delegon kërkesën RegistrationService.
     *
     * Nëse registration ekziston, kthehet lista e ndryshimeve:
     * null -> REGISTERED
     * REGISTERED -> ATTENDED
     *
     * Nëse registration nuk ekziston, service kthen
     * 404 Not Found.
     *
     * @param id ID e registration-it nga URL
     * @return lista me historinë e ndryshimeve të statusit
     */
//    1. getStatusHistory() — Add Status History
    @GET
    @Path("/{id}/status-history")
    public List<xxRegistrationStatusHistoryResponse> getStatusHistory(@PathParam("id") Long id) {
        return registrationService.getStatusHistory(id);
    }
}
