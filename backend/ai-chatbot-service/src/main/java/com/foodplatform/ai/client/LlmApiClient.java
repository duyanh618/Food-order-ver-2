package com.foodplatform.ai.client;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/")
@RegisterRestClient(configKey = "llm-api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface LlmApiClient {

    @POST
    @Path("/embeddings")
    OpenAiDtos.EmbeddingResponse createEmbedding(
            @HeaderParam("Authorization") String authorization,
            OpenAiDtos.EmbeddingRequest request);

    @POST
    @Path("/chat/completions")
    OpenAiDtos.ChatCompletionResponse createChatCompletion(
            @HeaderParam("Authorization") String authorization,
            OpenAiDtos.ChatCompletionRequest request);
}
