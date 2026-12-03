package com.foodplatform.gateway.security;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.consumer.InvalidJwtException;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;
import org.jose4j.keys.HmacKey;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@ApplicationScoped
public class JwtTokenVerifier {

    @ConfigProperty(name = "app.jwt.secret")
    String jwtSecret;

    @ConfigProperty(name = "app.jwt.issuer", defaultValue = "https://food-ordering-platform.local")
    String expectedIssuer;

    public AuthenticatedUser verifyAndExtract(String rawToken)
            throws InvalidJwtException, MalformedClaimException {
        HmacKey hmacKey = new HmacKey(jwtSecret.getBytes(StandardCharsets.UTF_8));
        JwtConsumer consumer = new JwtConsumerBuilder()
                .setRequireExpirationTime()
                .setAllowedClockSkewInSeconds(30)
                .setRequireSubject()
                .setExpectedIssuer(expectedIssuer)
                .setVerificationKey(hmacKey)
                .build();

        JwtClaims claims = consumer.processToClaims(rawToken);
        String userId = claims.getSubject();

        String email = null;
        if (claims.hasClaim("email")) {
            email = claims.getClaimValueAsString("email");
        } else if (claims.hasClaim("upn")) {
            email = claims.getClaimValueAsString("upn");
        }

        Set<String> roles = new LinkedHashSet<>();
        if (claims.hasClaim("groups")) {
            try {
                List<String> groups = claims.getStringListClaimValue("groups");
                if (groups != null) {
                    roles.addAll(groups);
                }
            } catch (Exception ignored) {
                String single = claims.getClaimValueAsString("groups");
                if (single != null && !single.isBlank()) {
                    roles.add(single);
                }
            }
        }
        if (roles.isEmpty() && claims.hasClaim("role")) {
            String roleClaim = claims.getClaimValueAsString("role");
            if (roleClaim != null && !roleClaim.isBlank()) {
                roles.add(roleClaim);
            }
        }

        String primaryRole = roles.isEmpty() ? "CUSTOMER" : roles.iterator().next();
        return new AuthenticatedUser(userId, email, primaryRole, roles);
    }
}
