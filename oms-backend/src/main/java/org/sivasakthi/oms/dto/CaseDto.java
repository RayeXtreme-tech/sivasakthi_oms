package org.sivasakthi.oms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CaseDto {
    @Min(value = 1, message = "id should be min 1")
    private long id;

    @NotNull
    private CompanyProductDto product;

    @Min(value = 1)
    private int quantity;
}
