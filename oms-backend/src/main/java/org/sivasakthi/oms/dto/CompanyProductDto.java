package org.sivasakthi.oms.dto;

import lombok.Data;

@Data
public class CompanyProductDto {
    private long id;
    private String name;
    private String category;
    private String company;
    private double price;
    private int perCase;
    private long productId;
}
