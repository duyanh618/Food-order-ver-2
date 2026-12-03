package com.foodplatform.gateway.resource;

import com.foodplatform.gateway.service.ReverseProxyService;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

@Path("/api")
public class ProxyGatewayResource {

    @Inject
    ReverseProxyService proxyService;

    @GET
    @Path("/{path: .*}")
    @RunOnVirtualThread
    public Response proxyGet(@Context UriInfo uriInfo,
                             @Context HttpHeaders headers,
                             @Context ContainerRequestContext requestContext) {
        return proxyService.forward("GET", uriInfo, headers, requestContext, null);
    }

    @POST
    @Path("/{path: .*}")
    @RunOnVirtualThread
    public Response proxyPost(@Context UriInfo uriInfo,
                              @Context HttpHeaders headers,
                              @Context ContainerRequestContext requestContext,
                              byte[] body) {
        return proxyService.forward("POST", uriInfo, headers, requestContext, body);
    }

    @PUT
    @Path("/{path: .*}")
    @RunOnVirtualThread
    public Response proxyPut(@Context UriInfo uriInfo,
                             @Context HttpHeaders headers,
                             @Context ContainerRequestContext requestContext,
                             byte[] body) {
        return proxyService.forward("PUT", uriInfo, headers, requestContext, body);
    }

    @PATCH
    @Path("/{path: .*}")
    @RunOnVirtualThread
    public Response proxyPatch(@Context UriInfo uriInfo,
                               @Context HttpHeaders headers,
                               @Context ContainerRequestContext requestContext,
                               byte[] body) {
        return proxyService.forward("PATCH", uriInfo, headers, requestContext, body);
    }

    @DELETE
    @Path("/{path: .*}")
    @RunOnVirtualThread
    public Response proxyDelete(@Context UriInfo uriInfo,
                                @Context HttpHeaders headers,
                                @Context ContainerRequestContext requestContext,
                                byte[] body) {
        return proxyService.forward("DELETE", uriInfo, headers, requestContext, body);
    }

    @HEAD
    @Path("/{path: .*}")
    @RunOnVirtualThread
    public Response proxyHead(@Context UriInfo uriInfo,
                              @Context HttpHeaders headers,
                              @Context ContainerRequestContext requestContext) {
        return proxyService.forward("HEAD", uriInfo, headers, requestContext, null);
    }
}
