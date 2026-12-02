package org.sivasakthi.oms.dto;

import lombok.Data;

@Data
public class CACreationDto {
    private long companyId;
    private String newCompanyName;
    private boolean create;
}
