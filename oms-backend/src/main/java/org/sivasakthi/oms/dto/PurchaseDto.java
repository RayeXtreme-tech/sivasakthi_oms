package org.sivasakthi.oms.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class PurchaseDto {
    private long id;
    private LocalDate date;
    private int noOfCases;
    private String status;
    private String description;
    private double transportCharge;
    private double transportChargeLocal;
    private double labourCharge;
    private List<CaseDto> cases;
    private List<SubCaseDto> subCases;
}
