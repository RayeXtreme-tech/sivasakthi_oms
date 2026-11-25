package org.sivasakthi.oms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class SubCaseDto {
    @Min(value = 1, message = "id should be min 1")
    private long id;

    @Size(min = 1)
    private List<SubCaseItemDto> items;
}
