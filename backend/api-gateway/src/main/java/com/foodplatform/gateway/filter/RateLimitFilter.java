package com.foodplatform.gateway.filter;

import com.foodplatform.gateway.dto.ErrorResponse;
import io.vertx.core.http.HttpServerRequest;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Provider
@Priority(Priorities.AUTHENTICATION - 50)
public class RateLimitFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final String PROP_LIMIT = "rateLimit.limit";
    private static final String PROP_REMAINING = "rateLimit.remaining";

    @ConfigProperty(name = "app.gateway.ratelimit.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "app.gateway.ratelimit.window-seconds", defaultValue = "60")
    int windowSeconds;

    @ConfigProperty(name = "app.gateway.ratelimit.default-max-requests", defaultValue = "120")
    int defaultMaxRequests;

    @ConfigProperty(name = "app.gateway.ratelimit.auth-max-requests", defaultValue = "20")
    int authMaxRequests;

    @ConfigProperty(name = "app.gateway.ratelimit.ai-max-requests", defaultValue = "30")
    int aiMaxRequests;

    @Inject
    HttpServerRequest httpServerRequest;

    private final Map<String, Deque<Long>> requestWindows = new ConcurrentHashMap<>();

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if (!enabled || "OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }

        String path = requestContext.getUriInfo().getPath();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        if (path.equals("/api/gateway/health") || path.startsWith("/q/")) {
            return;
        }

        String bucket;
        int maxRequests;
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/register")) {
            bucket = "auth";
            maxRequests = authMaxRequests;
        } else if (path.startsWith("/api/ai/chat")) {
            bucket = "ai";
            maxRequests = aiMaxRequests;
        } else {
            bucket = "general";
            maxRequests = defaultMaxRequests;
        }

        String clientIp = resolveClientIp(requestContext);
        String key = bucket + ":" + clientIp;
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;

        Deque<Long> timestamps = requestWindows.computeIfAbsent(key, k -> new ArrayDeque<>());
        int currentCount;
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && (now - timestamps.peekFirst()) >= windowMs) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                Object cidObj = requestContext.getProperty(CorrelationIdFilter.MDC_KEY);
                String cid = cidObj != null ? cidObj.toString() : null;
                ErrorResponse error = new ErrorResponse(
                        429,
                        "Too Many Requests",
                        "Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau " + windowSeconds + " giây.",
                        path,
                        cid
                );
                requestContext.abortWith(
                        Response.status(429)
                                .type(MediaType.APPLICATION_JSON)
                                .header("Retry-After", String.valueOf(windowSeconds))
                                .header("X-RateLimit-Limit", String.valueOf(maxRequests))
                                .header("X-RateLimit-Remaining", "0")
                                .entity(error)
                                .build()
                );
                return;
            }
            timestamps.addLast(now);
            currentCount = timestamps.size();
        }

        requestContext.setProperty(PROP_LIMIT, maxRequests);
        requestContext.setProperty(PROP_REMAINING, Math.max(0, maxRequests - currentCount));
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        Object limit = requestContext.getProperty(PROP_LIMIT);
        Object remaining = requestContext.getProperty(PROP_REMAINING);
        if (limit != null && remaining != null) {
            responseContext.getHeaders().putSingle("X-RateLimit-Limit", limit.toString());
            responseContext.getHeaders().putSingle("X-RateLimit-Remaining", remaining.toString());
        }
    }

    private String resolveClientIp(ContainerRequestContext ctx) {
        String forwarded = ctx.getHeaderString("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        try {
            if (httpServerRequest != null && httpServerRequest.remoteAddress() != null) {
                return httpServerRequest.remoteAddress().host();
            }
        } catch (Exception ignored) {
        }
        return "unknown";
    }
}
