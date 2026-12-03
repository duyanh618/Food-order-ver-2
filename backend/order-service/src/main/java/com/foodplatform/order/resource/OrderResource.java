package com.foodplatform.order.resource;

import com.foodplatform.order.dto.*;
import com.foodplatform.order.entity.OrderStatus;
import com.foodplatform.order.exception.ApiException;
import com.foodplatform.order.service.OrderService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/api/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OrderResource {

    @Inject
    OrderService orderService;

    @Inject
    JsonWebToken jwt;

    @POST
    @RolesAllowed({"CUSTOMER", "MANAGER", "ADMIN"})
    public Response createOrder(@Valid CreateOrderRequest request) {
        Long userId = extractUserId();
        String email = extractUserEmail();
        OrderResponse created = orderService.createOrder(userId, email, request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @GET
    @Path("/my")
    @RolesAllowed({"CUSTOMER", "MANAGER", "ADMIN"})
    public Response getMyOrders(
            @QueryParam("status") OrderStatus status,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("10") int size) {
        Long userId = extractUserId();
        return Response.ok(orderService.getMyOrders(userId, status, page, size)).build();
    }

    @GET
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response listAllOrders(
            @QueryParam("status") OrderStatus status,
            @QueryParam("keyword") String keyword,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("15") int size) {
        return Response.ok(orderService.listAllOrders(status, keyword, page, size)).build();
    }

    @GET
    @Path("/stats/summary")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response getStatsSummary() {
        return Response.ok(orderService.getOrderStatsSummary()).build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"CUSTOMER", "MANAGER", "ADMIN"})
    public Response getOrderById(@PathParam("id") Long id, @Context SecurityContext securityContext) {
        Long userId = extractUserId();
        boolean isStaff = securityContext.isUserInRole("MANAGER") || securityContext.isUserInRole("ADMIN");
        return Response.ok(orderService.getOrderById(id, userId, isStaff)).build();
    }

    @POST
    @Path("/{id}/cancel")
    @RolesAllowed({"CUSTOMER", "MANAGER", "ADMIN"})
    public Response cancelOrder(
            @PathParam("id") Long id,
            @Valid CancelOrderRequest request,
            @Context SecurityContext securityContext) {
        Long userId = extractUserId();
        boolean isStaff = securityContext.isUserInRole("MANAGER") || securityContext.isUserInRole("ADMIN");
        String reason = request != null ? request.getReason() : null;
        return Response.ok(orderService.cancelOrder(id, userId, isStaff, reason)).build();
    }

    @PATCH
    @Path("/{id}/status")
    @RolesAllowed({"MANAGER", "ADMIN"})
    public Response updateOrderStatus(@PathParam("id") Long id, @Valid UpdateOrderStatusRequest request) {
        return Response.ok(orderService.updateOrderStatus(id, request)).build();
    }

    private Long extractUserId() {
        String sub = jwt.getSubject();
        if (sub == null || sub.isBlank()) {
            throw new ApiException(Response.Status.UNAUTHORIZED, "Token không chứa thông tin định danh người dùng");
        }
        try {
            return Long.parseLong(sub);
        } catch (NumberFormatException e) {
            throw new ApiException(Response.Status.UNAUTHORIZED, "Định danh người dùng trong token không hợp lệ");
        }
    }

    private String extractUserEmail() {
        Object emailClaim = jwt.getClaim("email");
        if (emailClaim != null && !emailClaim.toString().isBlank()) {
            return emailClaim.toString();
        }
        return jwt.getName();
    }
}
