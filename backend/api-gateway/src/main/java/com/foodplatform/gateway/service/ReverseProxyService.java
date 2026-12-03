package com.foodplatform.gateway.service;

import com.foodplatform.gateway.config.GatewayRoutingConfig;
import com.foodplatform.gateway.dto.ErrorResponse;
import com.foodplatform.gateway.filter.CorrelationIdFilter;
import com.foodplatform.gateway.filter.GatewaySecurityFilter;
import com.foodplatform.gateway.security.AuthenticatedUser;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class ReverseProxyService {

    private static final Logger LOG = Logger.getLogger(ReverseProxyService.class);

    private static final Set<String> RESTRICTED_REQUEST_HEADERS = Set.of(
            "host", "connection", "content-length", "transfer-encoding",
            "upgrade", "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailer", "expect",
            "x-user-id", "x-user-email", "x-user-role"
    );

    private static final Set<String> HOP_BY_HOP_RESPONSE_HEADERS = Set.of(
            "transfer-encoding", "connection", "keep-alive",
            "content-length", "server", "date",
            "access-control-allow-origin", "access-control-allow-methods",
            "access-control-allow-headers", "access-control-allow-credentials",
            "access-control-expose-headers"
    );

    @Inject
    GatewayRoutingConfig routingConfig;

    @ConfigProperty(name = "app.gateway.proxy.connect-timeout-ms", defaultValue = "4000")
    int connectTimeoutMs;

    @ConfigProperty(name = "app.gateway.proxy.read-timeout-ms", defaultValue = "30000")
    int readTimeoutMs;

    private HttpClient httpClient;

    @PostConstruct
    void init() {
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public Response forward(String method, UriInfo uriInfo, HttpHeaders httpHeaders,
                            ContainerRequestContext requestContext, byte[] bodyBytes) {
        String rawPath = uriInfo.getPath();
        String path = rawPath.startsWith("/") ? rawPath : "/" + rawPath;
        String correlationId = resolveCorrelationId(requestContext);

        Optional<GatewayRoutingConfig.RouteTarget> targetOpt = routingConfig.resolveTarget(path);
        if (targetOpt.isEmpty()) {
            ErrorResponse notFound = new ErrorResponse(
                    404, "Not Found",
                    "Không tìm thấy tuyến đường dịch vụ cho: " + path,
                    path, correlationId
            );
            return Response.status(Response.Status.NOT_FOUND)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(notFound)
                    .build();
        }

        GatewayRoutingConfig.RouteTarget target = targetOpt.get();
        String rawQuery = uriInfo.getRequestUri().getRawQuery();
        String targetUrl = target.baseUrl() + path + (rawQuery != null && !rawQuery.isBlank() ? "?" + rawQuery : "");

        try {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .timeout(Duration.ofMillis(readTimeoutMs));

            copyRequestHeaders(httpHeaders, reqBuilder, correlationId, requestContext);

            HttpRequest.BodyPublisher publisher = (bodyBytes != null && bodyBytes.length > 0)
                    ? HttpRequest.BodyPublishers.ofByteArray(bodyBytes)
                    : HttpRequest.BodyPublishers.noBody();
            reqBuilder.method(method.toUpperCase(Locale.ROOT), publisher);

            LOG.debugf("Proxying %s %s -> [%s] %s", method, path, target.serviceName(), targetUrl);

            HttpResponse<byte[]> downstreamResponse = httpClient.send(
                    reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofByteArray()
            );

            return buildGatewayResponse(downstreamResponse, correlationId);
        } catch (HttpTimeoutException e) {
            LOG.errorf("Timeout calling %s (%s): %s", target.serviceName(), targetUrl, e.getMessage());
            ErrorResponse timeoutError = new ErrorResponse(
                    504, "Gateway Timeout",
                    "Dịch vụ " + target.serviceName() + " phản hồi quá thời gian quy định",
                    path, correlationId
            );
            return Response.status(504)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(timeoutError)
                    .build();
        } catch (IOException e) {
            LOG.errorf("Downstream connection error calling %s (%s): %s", target.serviceName(), targetUrl, e.getMessage());
            ErrorResponse badGateway = new ErrorResponse(
                    502, "Bad Gateway",
                    "Không thể kết nối tới dịch vụ " + target.serviceName(),
                    path, correlationId
            );
            return Response.status(502)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(badGateway)
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ErrorResponse interrupted = new ErrorResponse(
                    503, "Service Unavailable",
                    "Yêu cầu bị gián đoạn khi chuyển tiếp tới " + target.serviceName(),
                    path, correlationId
            );
            return Response.status(503)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(interrupted)
                    .build();
        }
    }

    private void copyRequestHeaders(HttpHeaders httpHeaders, HttpRequest.Builder reqBuilder,
                                    String correlationId, ContainerRequestContext requestContext) {
        if (httpHeaders != null) {
            MultivaluedMap<String, String> incoming = httpHeaders.getRequestHeaders();
            for (Map.Entry<String, List<String>> entry : incoming.entrySet()) {
                String headerName = entry.getKey();
                if (headerName == null) {
                    continue;
                }
                String lower = headerName.toLowerCase(Locale.ROOT);
                if (RESTRICTED_REQUEST_HEADERS.contains(lower)) {
                    continue;
                }
                for (String value : entry.getValue()) {
                    if (value != null) {
                        reqBuilder.header(headerName, value);
                    }
                }
            }
        }

        if (correlationId != null && !correlationId.isBlank()) {
            reqBuilder.setHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        }

        Object authObj = requestContext != null
                ? requestContext.getProperty(GatewaySecurityFilter.AUTH_USER_PROPERTY)
                : null;
        if (authObj instanceof AuthenticatedUser user) {
            if (user.userId() != null) {
                reqBuilder.setHeader("X-User-Id", user.userId());
            }
            if (user.email() != null) {
                reqBuilder.setHeader("X-User-Email", user.email());
            }
            if (user.primaryRole() != null) {
                reqBuilder.setHeader("X-User-Role", user.primaryRole());
            }
        }
    }

    private Response buildGatewayResponse(HttpResponse<byte[]> downstream, String correlationId) {
        int statusCode = downstream.statusCode();
        byte[] responseBody = downstream.body();

        Response.ResponseBuilder builder = Response.status(statusCode);

        for (Map.Entry<String, List<String>> entry : downstream.headers().map().entrySet()) {
            String key = entry.getKey();
            if (key == null) {
                continue;
            }
            String lower = key.toLowerCase(Locale.ROOT);
            if (HOP_BY_HOP_RESPONSE_HEADERS.contains(lower)) {
                continue;
            }
            for (String val : entry.getValue()) {
                builder.header(key, val);
            }
        }

        if (correlationId != null) {
            builder.header(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        }

        if (statusCode != 204 && statusCode != 304 && responseBody != null && responseBody.length > 0) {
            builder.entity(responseBody);
        }

        return builder.build();
    }

    private String resolveCorrelationId(ContainerRequestContext requestContext) {
        if (requestContext != null) {
            Object prop = requestContext.getProperty(CorrelationIdFilter.MDC_KEY);
            if (prop != null) {
                return prop.toString();
            }
        }
        Object mdc = MDC.get(CorrelationIdFilter.MDC_KEY);
        return mdc != null ? mdc.toString() : null;
    }
}
