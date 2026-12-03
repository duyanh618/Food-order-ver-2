package com.foodplatform.gateway.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class GatewayHealthResponse {
    private String status;
    private String gateway;
    private OffsetDateTime timestamp;
    private List<ServiceHealthDto> services;

    public GatewayHealthResponse() {
        this.timestamp = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getGateway() { return gateway; }
    public void setGateway(String gateway) { this.gateway = gateway; }

    public OffsetDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }

    public List<ServiceHealthDto> getServices() { return services; }
    public void setServices(List<ServiceHealthDto> services) { this.services = services; }
}
