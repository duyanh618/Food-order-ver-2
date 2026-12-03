package com.foodplatform.user.resource;

import com.foodplatform.user.dto.UpdateProfileRequest;
import com.foodplatform.user.dto.UpdateUserAdminRequest;
import com.foodplatform.user.dto.UserResponse;
import com.foodplatform.user.exception.ApiException;
import com.foodplatform.user.service.UserService;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.List;

@Path("/api/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

    @Inject
    UserService userService;

    @Inject
    JsonWebToken jwt;

    private Long extractCurrentUserId() {
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new ApiException(Response.Status.UNAUTHORIZED, "Token không chứa thông tin định danh người dùng");
        }
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException e) {
            throw new ApiException(Response.Status.UNAUTHORIZED, "Định danh người dùng trong token không hợp lệ");
        }
    }

    @GET
    @Path("/me")
    @Authenticated
    public Response getCurrentUser() {
        Long userId = extractCurrentUserId();
        return Response.ok(userService.getUserById(userId)).build();
    }

    @PUT
    @Path("/me")
    @Authenticated
    public Response updateCurrentUser(@Valid UpdateProfileRequest request) {
        Long userId = extractCurrentUserId();
        return Response.ok(userService.updateProfile(userId, request)).build();
    }

    @GET
    @Path("/{id}")
    @Authenticated
    public Response getUserById(@PathParam("id") Long id) {
        Long currentUserId = extractCurrentUserId();
        boolean isPrivileged = jwt.getGroups().contains("ADMIN") || jwt.getGroups().contains("MANAGER");
        if (!isPrivileged && !currentUserId.equals(id)) {
            throw new ApiException(Response.Status.FORBIDDEN, "Không có quyền truy cập thông tin người dùng khác");
        }
        return Response.ok(userService.getUserById(id)).build();
    }

    @GET
    @RolesAllowed({"ADMIN"})
    public Response getAllUsers() {
        List<UserResponse> users = userService.getAllUsers();
        return Response.ok(users).build();
    }

    @PATCH
    @Path("/{id}")
    @RolesAllowed({"ADMIN"})
    public Response updateUserByAdmin(@PathParam("id") Long id, UpdateUserAdminRequest request) {
        return Response.ok(userService.updateUserByAdmin(id, request)).build();
    }
}
