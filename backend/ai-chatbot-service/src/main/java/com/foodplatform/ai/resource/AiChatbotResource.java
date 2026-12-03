package com.foodplatform.ai.resource;

import com.foodplatform.ai.dto.ChatRequest;
import com.foodplatform.ai.service.RagChatService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/api/ai")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AiChatbotResource {

    @Inject
    RagChatService ragChatService;

    @Inject
    JsonWebToken jwt;

    @POST
    @Path("/chat")
    @PermitAll
    public Response chat(@Valid ChatRequest request) {
        Long userId = extractOptionalUserId();
        return Response.ok(ragChatService.chat(request, userId)).build();
    }

    @GET
    @Path("/sessions/{sessionId}/messages")
    @PermitAll
    public Response getSessionMessages(@PathParam("sessionId") String sessionId) {
        return Response.ok(ragChatService.getSessionMessages(sessionId)).build();
    }

    @POST
    @Path("/knowledge/reindex")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response reindexKnowledge() {
        return Response.ok(ragChatService.reindexKnowledgeBase()).build();
    }

    @GET
    @Path("/health")
    @PermitAll
    public Response health() {
        return Response.ok(ragChatService.getHealthSummary()).build();
    }

    private Long extractOptionalUserId() {
        try {
            if (jwt != null && jwt.getSubject() != null && !jwt.getSubject().isBlank()) {
                return Long.parseLong(jwt.getSubject());
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
