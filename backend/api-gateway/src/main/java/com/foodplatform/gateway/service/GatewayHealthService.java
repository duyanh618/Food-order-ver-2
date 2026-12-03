package com.foodplatform.gateway.service;

import com.foodplatform.gateway.config.GatewayRoutingConfig;
import com.foodplatform.gateway.dto.GatewayHealthResponse;
import com.foodplatform.gateway.dto.ServiceHealthDto;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@ApplicationScoped
public class GatewayHealthService {

    @Inject
    GatewayRoutingConfig routingConfig;

    private HttpClient probeClient;

    @PostConstruct
    void init() {
        this.probeClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    public GatewayHealthResponse checkAllServices() {
        Map<String, String> services = routingConfig.getAllServiceBaseUrls();
        List<CompletableFuture<ServiceHealthDto>> futures = new ArrayList<>();

        for (Map.Entry<String, String> entry : services.entrySet()) {
            String serviceName = entry.getKey();
            String baseUrl = entry.getValue();
            futures.add(CompletableFuture.supplyAsync(() -> probeService(serviceName, baseUrl)));
        }

        List<ServiceHealthDto> results = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        boolean allUp = results.stream().allMatch(s -> "UP".equals(s.getStatus()));

        GatewayHealthResponse response = new GatewayHealthResponse();
        response.setGateway("api-gateway");
        response.setStatus(allUp ? "UP" : "DEGRADED");
        response.setServices(results);
        return response;
    }

    private ServiceHealthDto probeService(String serviceName, String baseUrl) {
        ServiceHealthDto dto = new ServiceHealthDto();
        dto.setService(serviceName);
        dto.setBaseUrl(baseUrl);

        String healthPath = "ai-chatbot-service".equals(serviceName)
                ? "/api/ai/health"
                : "/q/health/live";

        long start = System.currentTimeMillis();
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + healthPath))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> res = probeClient.send(req, HttpResponse.BodyHandlers.ofString());
            long latency = System.currentTimeMillis() - start;
            dto.setHttpStatus(res.statusCode());
            dto.setLatencyMs(latency);
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                dto.setStatus("UP");
                dto.setDetail("Healthy (" + healthPath + ")");
            } else {
                dto.setStatus("DOWN");
                dto.setDetail("HTTP " + res.statusCode() + " from " + healthPath);
            }
        } catch (Exception e) {
            dto.setHttpStatus(0);
            dto.setLatencyMs(System.currentTimeMillis() - start);
            dto.setStatus("DOWN");
            dto.setDetail(e.getClass().getSimpleName() + ": " + (e.getMessage() != null ? e.getMessage() : "unreachable"));
        }
        return dto;
    }
}
