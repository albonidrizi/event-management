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
import com.example.eventmanagement.dto.response.RegistrationStatusHistoryResponse;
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

    @POST
    @Path("/{id}/check-in")
    public RegistrationResponse checkIn(@PathParam("id") Long id) {
        return registrationService.checkIn(id);
    }

    @GET
    @Path("/{id}/status-history")
    public List<RegistrationStatusHistoryResponse> getStatusHistory(@PathParam("id") Long id) {
        return registrationService.getStatusHistory(id);
    }
}
