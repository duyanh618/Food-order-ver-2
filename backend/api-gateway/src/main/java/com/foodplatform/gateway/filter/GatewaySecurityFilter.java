package com.foodplatform.gateway.filter;

import com.foodplatform.gateway.dto.ErrorResponse;
import com.foodplatform.gateway.security.AuthenticatedUser;
import com.foodplatform.gateway.security.JwtTokenVerifier;
import com.foodplatform.gateway.security.RouteAccessPolicy;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.consumer.InvalidJwtException;

import java.util.Set;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class GatewaySecurityFilter implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(GatewaySecurityFilter.class);
    public static final String AUTH_USER_PROPERTY = "gateway.authenticatedUser";

    @Inject
    JwtTokenVerifier jwtTokenVerifier;

    @Inject
    RouteAccessPolicy routeAccessPolicy;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String method = requestContext.getMethod();
        String path = requestContext.getUriInfo().getPath();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        RouteAccessPolicy.AccessLevel accessLevel = routeAccessPolicy.evaluate(method, path);
        String authHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        AuthenticatedUser authenticatedUser = null;

        if (authHeader != null && !authHeader.isBlank()) {
            if (!authHeader.startsWith("Bearer ") || authHeader.length() <= 7) {
                abortWithJson(requestContext, Response.Status.UNAUTHORIZED,
                        "Định dạng Authorization header phải là 'Bearer <token>'", path);
                return;
            }
            String token = authHeader.substring(7).trim();
            try {
                authenticatedUser = jwtTokenVerifier.verifyAndExtract(token);
                requestContext.setProperty(AUTH_USER_PROPERTY, authenticatedUser);
            } catch (InvalidJwtException | MalformedClaimException e) {
                LOG.debugf("JWT verification failed on %s %s: %s", method, path, e.getMessage());
                abortWithJson(requestContext, Response.Status.UNAUTHORIZED,
                        "Phiên đăng nhập không hợp lệ hoặc đã hết hạn", path);
                return;
            }
        }

        if (accessLevel == RouteAccessPolicy.AccessLevel.PUBLIC) {
            return;
        }

        if (authenticatedUser == null) {
            abortWithJson(requestContext, Response.Status.UNAUTHORIZED,
                    "Yêu cầu đăng nhập (Bearer token) để truy cập tài nguyên này", path);
            return;
        }

        Set<String> requiredRoles = routeAccessPolicy.requiredRolesFor(accessLevel);
        if (!authenticatedUser.hasAnyRole(requiredRoles)) {
            abortWithJson(requestContext, Response.Status.FORBIDDEN,
                    "Tài khoản của bạn không có quyền thực hiện thao tác này", path);
        }
    }

    private void abortWithJson(ContainerRequestContext ctx, Response.Status status, String message, String path) {
        Object cidObj = ctx.getProperty(CorrelationIdFilter.MDC_KEY);
        String cid = cidObj != null ? cidObj.toString() : null;
        ErrorResponse body = new ErrorResponse(
                status.getStatusCode(),
                status.getReasonPhrase(),
                message,
                path,
                cid
        );
        ctx.abortWith(
                Response.status(status)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(body)
                        .build()
        );
    }
}
