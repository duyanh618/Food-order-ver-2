package com.foodplatform.gateway.dto;

public class ServiceHealthDto {
    private String service;
    private String baseUrl;
    private String status;
    private int httpStatus;
    private long latencyMs;
    private String detail;

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getHttpStatus() { return httpStatus; }
    public void setHttpStatus(int httpStatus) { this.httpStatus = httpStatus; }

    public long getLatencyMs() { return latencyMs; }
    public void setLatencyMs(long latencyMs) { this.latencyMs = latencyMs; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
