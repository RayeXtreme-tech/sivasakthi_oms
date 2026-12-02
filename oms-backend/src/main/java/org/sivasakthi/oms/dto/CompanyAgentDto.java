package org.sivasakthi.oms.dto;

import lombok.Data;

@Data
public class CompanyAgentDto {
    private long id;
    private long agentId;
    private String agent;
    private long companyId;
    private String company;
    private int totalProducts;
    private int totalCases;
    private double totalPurchases;
    private double balance;
}
