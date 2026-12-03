package com.foodplatform.order.dto;

import java.math.BigDecimal;
import java.util.Map;

public class OrderStatsSummary {
    private long totalOrders;
    private BigDecimal completedRevenue;
    private BigDecimal activePipelineRevenue;
    private Map<String, Long> countByStatus;

    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }

    public BigDecimal getCompletedRevenue() { return completedRevenue; }
    public void setCompletedRevenue(BigDecimal completedRevenue) { this.completedRevenue = completedRevenue; }

    public BigDecimal getActivePipelineRevenue() { return activePipelineRevenue; }
    public void setActivePipelineRevenue(BigDecimal activePipelineRevenue) { this.activePipelineRevenue = activePipelineRevenue; }

    public Map<String, Long> getCountByStatus() { return countByStatus; }
    public void setCountByStatus(Map<String, Long> countByStatus) { this.countByStatus = countByStatus; }
}
