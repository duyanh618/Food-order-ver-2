package com.foodplatform.product.resource;

import com.foodplatform.product.dto.CategoryRequest;
import com.foodplatform.product.dto.CategoryResponse;
import com.foodplatform.product.dto.PageResponse;
import com.foodplatform.product.dto.ProductResponse;
import com.foodplatform.product.service.CategoryService;
import com.foodplatform.product.service.ProductService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/api/categories")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CategoryResource {

    @Inject
    CategoryService categoryService;

    @Inject
    ProductService productService;

    @GET
    @PermitAll
    public Response getAllCategories(@QueryParam("includeInactive") @DefaultValue("false") boolean includeInactive) {
        List<CategoryResponse> categories = categoryService.getAllCategories(includeInactive);
        return Response.ok(categories).build();
    }

    @GET
    @Path("/{id}")
    @PermitAll
    public Response getCategoryById(@PathParam("id") Long id) {
        return Response.ok(categoryService.getCategoryById(id)).build();
    }

    @GET
    @Path("/{id}/products")
    @PermitAll
    public Response getProductsByCategory(
            @PathParam("id") Long id,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("12") int size) {
        PageResponse<ProductResponse> result = productService.listProductsByCategory(id, page, size);
        return Response.ok(result).build();
    }

    @POST
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response createCategory(@Valid CategoryRequest request) {
        CategoryResponse created = categoryService.createCategory(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response updateCategory(@PathParam("id") Long id, @Valid CategoryRequest request) {
        return Response.ok(categoryService.updateCategory(id, request)).build();
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response deleteCategory(@PathParam("id") Long id) {
        categoryService.deleteCategory(id);
        return Response.noContent().build();
    }
}
