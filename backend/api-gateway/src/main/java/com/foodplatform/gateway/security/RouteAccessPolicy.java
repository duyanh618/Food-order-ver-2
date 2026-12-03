package com.foodplatform.gateway.security;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.Locale;
import java.util.Set;

@ApplicationScoped
public class RouteAccessPolicy {

    public enum AccessLevel {
        PUBLIC,
        AUTHENTICATED,
        MANAGER_OR_ADMIN,
        STAFF_OR_ABOVE,
        ADMIN_ONLY
    }

    private static final Set<String> MANAGER_ADMIN_ROLES = Set.of("MANAGER", "ADMIN");
    private static final Set<String> STAFF_ABOVE_ROLES = Set.of("STAFF", "MANAGER", "ADMIN");
    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN");

    public AccessLevel evaluate(String httpMethod, String path) {
        String method = httpMethod != null ? httpMethod.toUpperCase(Locale.ROOT) : "GET";
        String norm = path != null ? path : "/";

        if ("OPTIONS".equals(method)) {
            return AccessLevel.PUBLIC;
        }

        // Gateway & Quarkus health/docs
        if (norm.equals("/api/gateway/health") || norm.startsWith("/q/")) {
            return AccessLevel.PUBLIC;
        }

        // Auth endpoints
        if (norm.equals("/api/auth/login")
                || norm.equals("/api/auth/register")
                || norm.equals("/api/auth/refresh")) {
            return AccessLevel.PUBLIC;
        }
        if (norm.startsWith("/api/auth/")) {
            return AccessLevel.AUTHENTICATED;
        }

        // User management endpoints
        if (norm.equals("/api/users") && "GET".equals(method)) {
            return AccessLevel.ADMIN_ONLY;
        }
        if (norm.startsWith("/api/users")) {
            return AccessLevel.AUTHENTICATED;
        }

        // Category & Product catalog endpoints
        if (norm.equals("/api/products/knowledge")) {
            return AccessLevel.MANAGER_OR_ADMIN;
        }
        if (norm.startsWith("/api/categories") || norm.startsWith("/api/products")) {
            if ("GET".equals(method) || "HEAD".equals(method)) {
                return AccessLevel.PUBLIC;
            }
            return AccessLevel.MANAGER_OR_ADMIN;
        }

        // Cart endpoints support both Guest (X-Session-Id) and Logged-in Customer
        if (norm.startsWith("/api/cart")) {
            return AccessLevel.PUBLIC;
        }

        // Orders & Payments require authentication
        if (norm.startsWith("/api/orders")) {
            if ("PATCH".equals(method) && norm.endsWith("/status")) {
                return AccessLevel.STAFF_OR_ABOVE;
            }
            return AccessLevel.AUTHENTICATED;
        }
        if (norm.startsWith("/api/payments")) {
            return AccessLevel.AUTHENTICATED;
        }

        // AI Chatbot endpoints
        if (norm.equals("/api/ai/knowledge/reindex")) {
            return AccessLevel.MANAGER_OR_ADMIN;
        }
        if (norm.equals("/api/ai/chat")
                || norm.equals("/api/ai/health")
                || norm.startsWith("/api/ai/sessions/")) {
            return AccessLevel.PUBLIC;
        }
        if (norm.startsWith("/api/ai")) {
            return AccessLevel.AUTHENTICATED;
        }

        return AccessLevel.PUBLIC;
    }

    public Set<String> requiredRolesFor(AccessLevel level) {
        return switch (level) {
            case MANAGER_OR_ADMIN -> MANAGER_ADMIN_ROLES;
            case STAFF_OR_ABOVE -> STAFF_ABOVE_ROLES;
            case ADMIN_ONLY -> ADMIN_ROLES;
            default -> Set.of();
        };
    }
}
