package com.foodplatform.product.resource;

import com.foodplatform.product.dto.PageResponse;
import com.foodplatform.product.dto.ProductKnowledgeItem;
import com.foodplatform.product.dto.ProductRequest;
import com.foodplatform.product.dto.ProductResponse;
import com.foodplatform.product.service.ProductService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/api/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProductResource {

    @Inject
    ProductService productService;

    @GET
    @PermitAll
    public Response listProducts(
            @QueryParam("categoryId") Long categoryId,
            @QueryParam("featured") Boolean featured,
            @QueryParam("includeInactive") @DefaultValue("false") boolean includeInactive,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("12") int size) {
        PageResponse<ProductResponse> result = productService.listProducts(categoryId, featured, includeInactive, page, size);
        return Response.ok(result).build();
    }

    @GET
    @Path("/search")
    @PermitAll
    public Response searchProducts(
            @QueryParam("name") @DefaultValue("") String name,
            @QueryParam("includeInactive") @DefaultValue("false") boolean includeInactive,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("12") int size) {
        PageResponse<ProductResponse> result = productService.searchProducts(name, includeInactive, page, size);
        return Response.ok(result).build();
    }

    @GET
    @Path("/featured")
    @PermitAll
    public Response getFeaturedProducts(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("8") int size) {
        PageResponse<ProductResponse> result = productService.listProducts(null, true, false, page, size);
        return Response.ok(result).build();
    }

    @GET
    @Path("/knowledge")
    @PermitAll
    public Response getKnowledgeDocuments() {
        List<ProductKnowledgeItem> items = productService.exportKnowledgeDocuments();
        return Response.ok(items).build();
    }

    @GET
    @Path("/{id}")
    @PermitAll
    public Response getProductById(@PathParam("id") Long id) {
        return Response.ok(productService.getProductById(id)).build();
    }

    @POST
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response createProduct(@Valid ProductRequest request) {
        ProductResponse created = productService.createProduct(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response updateProduct(@PathParam("id") Long id, @Valid ProductRequest request) {
        return Response.ok(productService.updateProduct(id, request)).build();
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response deleteProduct(@PathParam("id") Long id) {
        productService.deleteProduct(id);
        return Response.noContent().build();
    }
}
