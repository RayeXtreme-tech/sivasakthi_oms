package org.sivasakthi.oms.service;

import lombok.RequiredArgsConstructor;
import org.sivasakthi.oms.dto.AgentDto;
import org.sivasakthi.oms.dto.CACreationDto;
import org.sivasakthi.oms.dto.CompanyAgentDto;
import org.sivasakthi.oms.dto.CompanyDto;
import org.sivasakthi.oms.entity.Agent;
import org.sivasakthi.oms.entity.Company;
import org.sivasakthi.oms.entity.CompanyAgent;
import org.sivasakthi.oms.exception.SSProgrammingException;
import org.sivasakthi.oms.exception.SSResourceException;
import org.sivasakthi.oms.mapper.AgentMapper;
import org.sivasakthi.oms.mapper.CompanyAgentMapper;
import org.sivasakthi.oms.mapper.CompanyMapper;
import org.sivasakthi.oms.repository.AgentRepo;
import org.sivasakthi.oms.repository.CompanyAgentRepo;
import org.sivasakthi.oms.repository.CompanyProductRepo;
import org.sivasakthi.oms.repository.CompanyRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AgentService {

    private final AgentRepo agentRepo;
    private final CompanyRepo companyRepo;
    private final CompanyAgentRepo companyAgentRepo;
    private final CompanyProductRepo companyProductRepo;

    //Agent - Basic
    @Transactional
    public AgentDto createAgent(String name) {
        validateAgentName(name);
        Agent agent = new Agent();
        agent.setName(name.trim());
        return AgentMapper.toDto(agentRepo.save(agent));
    }

    @Transactional
    public AgentDto updateAgent(long id, String name) {
        validateAgentName(name);
        Agent agent = getAgentById(id);
        agent.setName(name);
        return AgentMapper.toDto(agentRepo.save(agent));
    }

    public List<AgentDto> getAgents() {
        return agentRepo.findAll().stream()
                .map(this::convertAgentDto)
                .toList();
    }

    public AgentDto getAgentDetails(long id) {
        return convertAgentDto(getAgentById(id));
    }

    @Transactional
    public String deleteAgentById(long id) {
        Agent agent = getAgentById(id);
        List<CompanyAgent> companyAgents = companyAgentRepo.findByAgent(agent);
        companyAgentRepo.deleteAll(companyAgents);
        agentRepo.delete(agent);
        return "Agent with Id - " + id + " has been deleted successfully";
    }

    //CompanyAgent - Basic
    @Transactional
    public CompanyAgentDto createCompanyAgent(long id, CACreationDto creationDto) {
        Agent agent = getAgentById(id);
        Company company;
        if(creationDto.isCreate()) {
            validateCompanyName(creationDto.getNewCompanyName());
            company = new Company();
            company.setName(creationDto.getNewCompanyName());
            company = companyRepo.save(company);
        } else {
            company = getCompanyById(creationDto.getCompanyId());
        }

        CompanyAgent companyAgent = new CompanyAgent();
        companyAgent.setAgent(agent);
        companyAgent.setCompany(company);
        return CompanyAgentMapper.toDto(companyAgentRepo.save(companyAgent));
    }

    @Transactional
    public String deleteCompanyAgent(long id) {
        CompanyAgent companyAgent = getCompanyAgentById(id);
        if(!companyProductRepo.findByCompanyAgent(companyAgent).isEmpty()) {
            throw new SSProgrammingException("Some products linked to this company agent.");
        }
        companyAgentRepo.delete(companyAgent);
        return "CompanyAgent with id " + id + " has been deleted successfully";
    }

    public List<CompanyAgentDto> getCompanyAgents(long id) {
        Agent agent = getAgentById(id);
        return companyAgentRepo.findByAgent(agent).stream()
                .map(CompanyAgentMapper::toDto)
                .toList();
    }

    public List<CompanyDto> getCompanies() {
        return companyRepo.findAll().stream()
                .map(CompanyMapper::toDto)
                .toList();
    }

    //private methods
    private Agent getAgentById(Long id) {
        return agentRepo.findById(id)
                .orElseThrow(() -> new SSResourceException("Unknown Agent Id : " + id));
    }

    private Company getCompanyById(Long id) {
        return companyRepo.findById(id)
                .orElseThrow(() -> new SSResourceException("Unknown Company Id : " + id));
    }

    private CompanyAgent getCompanyAgentById(Long id) {
        return companyAgentRepo.findById(id)
                .orElseThrow(() -> new SSResourceException("Unknown CompanyAgent Id : " + id));
    }

    private void validateAgentName(String name) {
        List<String> agentNames = agentRepo.findAll().stream()
                .map(Agent::getName)
                .map(String::toLowerCase)
                .toList();
        if(agentNames.contains(name.trim().toLowerCase())) {
            throw new SSProgrammingException("Duplicate agent name.");
        }
    }

    private void validateCompanyName(String name) {
        List<String> companyNames = companyRepo.findAll().stream()
                .map(Company::getName)
                .map(String::toLowerCase)
                .toList();
        if(companyNames.contains(name.trim().toLowerCase())) {
            throw new SSProgrammingException("Duplicate company name.");
        }
    }

    private AgentDto convertAgentDto(Agent agent) {
        AgentDto agentDto = AgentMapper.toDto(agent);
        List<CompanyAgentDto> companyAgents = companyAgentRepo.findByAgent(agent).stream()
                .map(CompanyAgentMapper::toDto)
                .toList();
        agentDto.setCompanies(companyAgents);
        return agentDto;
    }
}
