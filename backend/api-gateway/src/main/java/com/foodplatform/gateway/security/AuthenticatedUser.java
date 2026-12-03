package com.foodplatform.gateway.security;

import java.util.Set;

public record AuthenticatedUser(
        String userId,
        String email,
        String primaryRole,
        Set<String> roles
) {
    public boolean hasAnyRole(Set<String> requiredRoles) {
        if (requiredRoles == null || requiredRoles.isEmpty()) {
            return true;
        }
        if (roles == null || roles.isEmpty()) {
            return false;
        }
        for (String req : requiredRoles) {
            if (roles.contains(req)) {
                return true;
            }
        }
        return false;
    }
}
