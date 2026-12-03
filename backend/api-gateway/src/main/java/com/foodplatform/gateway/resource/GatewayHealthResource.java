package com.foodplatform.gateway.resource;

import com.foodplatform.gateway.service.GatewayHealthService;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/gateway")
@Produces(MediaType.APPLICATION_JSON)
public class GatewayHealthResource {

    @Inject
    GatewayHealthService healthService;

    @GET
    @Path("/health")
    @RunOnVirtualThread
    public Response aggregatedHealth() {
        return Response.ok(healthService.checkAllServices()).build();
    }
}
