package com.foodplatform.gateway.config;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class GatewayRoutingConfig {

    @ConfigProperty(name = "app.gateway.services.user-url", defaultValue = "http://localhost:8081")
    String userServiceUrl;

    @ConfigProperty(name = "app.gateway.services.product-url", defaultValue = "http://localhost:8082")
    String productServiceUrl;

    @ConfigProperty(name = "app.gateway.services.order-url", defaultValue = "http://localhost:8083")
    String orderServiceUrl;

    @ConfigProperty(name = "app.gateway.services.ai-url", defaultValue = "http://localhost:8084")
    String aiServiceUrl;

    public record RouteTarget(String serviceName, String baseUrl) {}

    public Optional<RouteTarget> resolveTarget(String requestPath) {
        if (requestPath == null) {
            return Optional.empty();
        }
        String normalized = requestPath.startsWith("/") ? requestPath : "/" + requestPath;

        if (matchesPrefix(normalized, "/api/auth") || matchesPrefix(normalized, "/api/users")) {
            return Optional.of(new RouteTarget("user-service", trimTrailingSlash(userServiceUrl)));
        }
        if (matchesPrefix(normalized, "/api/categories") || matchesPrefix(normalized, "/api/products")) {
            return Optional.of(new RouteTarget("product-service", trimTrailingSlash(productServiceUrl)));
        }
        if (matchesPrefix(normalized, "/api/cart")
                || matchesPrefix(normalized, "/api/orders")
                || matchesPrefix(normalized, "/api/payments")) {
            return Optional.of(new RouteTarget("order-service", trimTrailingSlash(orderServiceUrl)));
        }
        if (matchesPrefix(normalized, "/api/ai")) {
            return Optional.of(new RouteTarget("ai-chatbot-service", trimTrailingSlash(aiServiceUrl)));
        }
        return Optional.empty();
    }

    public Map<String, String> getAllServiceBaseUrls() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("user-service", trimTrailingSlash(userServiceUrl));
        map.put("product-service", trimTrailingSlash(productServiceUrl));
        map.put("order-service", trimTrailingSlash(orderServiceUrl));
        map.put("ai-chatbot-service", trimTrailingSlash(aiServiceUrl));
        return map;
    }

    private boolean matchesPrefix(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
