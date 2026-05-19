package com.example.eventmanagement.config;

import javax.ws.rs.ApplicationPath;

import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

@ApplicationPath("/api")
public class EventManagementApplication extends ResourceConfig {

    public EventManagementApplication() {
        packages("com.example.eventmanagement");
        register(JacksonFeature.class);
        register(JacksonObjectMapperProvider.class);
    }
}
