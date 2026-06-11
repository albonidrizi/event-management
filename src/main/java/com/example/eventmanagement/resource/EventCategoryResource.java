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

import com.example.eventmanagement.dto.request.EventCategoryRequest;
import com.example.eventmanagement.dto.response.EventCategoryResponse;
import com.example.eventmanagement.service.Interface.EventCategoryService;
import com.example.eventmanagement.service.EventCategoryServiceImpl;

@Path("/event-categories")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EventCategoryResource {

    private final EventCategoryService categoryService = new EventCategoryServiceImpl();

    @GET
    public List<EventCategoryResponse> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @GET
    @Path("/{id}")
    public EventCategoryResponse getCategoryById(@PathParam("id") Long id) {
        return categoryService.getCategoryById(id);
    }

    @POST
    public Response createCategory(EventCategoryRequest request, @Context UriInfo uriInfo) {
        EventCategoryResponse response = categoryService.createCategory(request);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(response.getId())).build();
        return Response.created(location).entity(response).build();
    }

    @PUT
    @Path("/{id}")
    public EventCategoryResponse updateCategory(@PathParam("id") Long id, EventCategoryRequest request) {
        return categoryService.updateCategory(id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response deleteCategory(@PathParam("id") Long id) {
        categoryService.deleteCategory(id);
        return Response.noContent().build();
    }
}
