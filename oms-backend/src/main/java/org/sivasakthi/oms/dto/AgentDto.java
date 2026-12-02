package org.sivasakthi.oms.dto;

import lombok.Data;

import java.util.List;

@Data
public class AgentDto {
    private long id;
    private String name;
    private int totalProducts;
    private int totalCases;
    private double totalPurchases;
    private double totalPayments;
    private List<CompanyAgentDto> companies;
}
