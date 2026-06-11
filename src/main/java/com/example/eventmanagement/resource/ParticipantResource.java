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

import com.example.eventmanagement.dto.request.ParticipantRequest;
import com.example.eventmanagement.dto.response.ParticipantResponse;
import com.example.eventmanagement.service.Interface.ParticipantService;
import com.example.eventmanagement.service.ParticipantServiceImpl;

@Path("/participants")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ParticipantResource {

    private final ParticipantService participantService = new ParticipantServiceImpl();

    @GET
    public List<ParticipantResponse> getAllParticipants() {
        return participantService.getAllParticipants();
    }

    @GET
    @Path("/{id}")
    public ParticipantResponse getParticipantById(@PathParam("id") Long id) {
        return participantService.getParticipantById(id);
    }

    @POST
    public Response createParticipant(ParticipantRequest request, @Context UriInfo uriInfo) {
        ParticipantResponse response = participantService.createParticipant(request);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(response.getId())).build();
        return Response.created(location).entity(response).build();
    }

    @PUT
    @Path("/{id}")
    public ParticipantResponse updateParticipant(@PathParam("id") Long id, ParticipantRequest request) {
        return participantService.updateParticipant(id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response deleteParticipant(@PathParam("id") Long id) {
        participantService.deleteParticipant(id);
        return Response.noContent().build();
    }
}
