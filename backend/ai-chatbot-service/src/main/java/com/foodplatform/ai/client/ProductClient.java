package com.foodplatform.ai.client;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.List;

@Path("/api/products")
@RegisterRestClient(configKey = "product-service")
@Produces(MediaType.APPLICATION_JSON)
public interface ProductClient {

    @GET
    @Path("/knowledge")
    List<ProductKnowledgeItemDto> getKnowledgeDocuments();
}
