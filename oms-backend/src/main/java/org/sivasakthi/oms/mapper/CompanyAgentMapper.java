package org.sivasakthi.oms.mapper;

import org.sivasakthi.oms.dto.CompanyAgentDto;
import org.sivasakthi.oms.entity.CompanyAgent;

public class CompanyAgentMapper {

    public static CompanyAgentDto toDto(CompanyAgent companyAgent) {
        CompanyAgentDto companyAgentDto = new CompanyAgentDto();
        companyAgentDto.setId(companyAgent.getId());
        companyAgentDto.setCompanyId(companyAgent.getCompany().getId());
        companyAgentDto.setCompany(companyAgent.getCompany().getName());
        companyAgentDto.setAgentId(companyAgent.getAgent().getId());
        companyAgentDto.setAgent(companyAgent.getAgent().getName());
        return companyAgentDto;
    }
}
