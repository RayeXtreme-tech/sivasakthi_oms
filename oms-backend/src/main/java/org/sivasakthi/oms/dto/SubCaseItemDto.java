package org.sivasakthi.oms.dto;

import lombok.Data;

@Data
public class SubCaseItemDto {
    private long id;
    private CompanyProductDto product;
    private int quantity;
}
