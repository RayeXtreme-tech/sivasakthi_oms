package org.sivasakthi.oms.dto;

import lombok.Data;

import java.util.List;

@Data
public class AgentAnalyticsDto {
    private List<Double> monthWisePurchase;
    private List<Double> monthWisePayment;
    private List<Double> trendWisePurchase;
    private List<Double> trendWisePayment;
}
