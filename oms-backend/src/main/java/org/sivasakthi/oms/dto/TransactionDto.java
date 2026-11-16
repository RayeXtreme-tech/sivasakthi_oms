package org.sivasakthi.oms.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class TransactionDto {
    private LocalDate date;
    private double totalPurchases;
    private double totalPayments;
    private List<Double> purchases;
    private List<Double> payments;
    private double balance;
}
