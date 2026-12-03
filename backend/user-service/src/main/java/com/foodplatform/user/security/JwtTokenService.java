package com.foodplatform.user.security;

import com.foodplatform.user.entity.User;
import io.smallrye.jwt.algorithm.SignatureAlgorithm;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;

@ApplicationScoped
public class JwtTokenService {

    @ConfigProperty(name = "mp.jwt.verify.issuer", defaultValue = "https://food-ordering-platform.local")
    String issuer;

    @ConfigProperty(name = "app.jwt.secret")
    String jwtSecret;

    @ConfigProperty(name = "app.jwt.expiration-seconds", defaultValue = "86400")
    long expirationSeconds;

    public String generateToken(User user) {
        SecretKey secretKey = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return Jwt.issuer(issuer)
                .subject(String.valueOf(user.getId()))
                .upn(user.getEmail())
                .groups(Set.of(user.getRole().name()))
                .claim("userId", user.getId())
                .claim("email", user.getEmail())
                .claim("fullName", user.getFullName())
                .claim("role", user.getRole().name())
                .expiresIn(Duration.ofSeconds(expirationSeconds))
                .jws()
                .algorithm(SignatureAlgorithm.HS256)
                .sign(secretKey);
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
