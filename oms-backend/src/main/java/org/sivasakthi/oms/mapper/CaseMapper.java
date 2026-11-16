package org.sivasakthi.oms.mapper;

import org.sivasakthi.oms.dto.CaseDto;
import org.sivasakthi.oms.dto.CategoryDto;
import org.sivasakthi.oms.dto.CompanyProductDto;
import org.sivasakthi.oms.entity.*;

public class CaseMapper {

    public static CaseDto toDto(Object caseObj) {
        CaseDto caseDto = new CaseDto();
        if(caseObj instanceof CompanyCase companyCase) {
            CompanyProductDto product = CostPriceMapper.toDto(companyCase.getCostPrice());
            caseDto.setId(companyCase.getId());
            caseDto.setProduct(product);
            caseDto.setQuantity(companyCase.getQuantity());
        }
        return caseDto;
    }
}
