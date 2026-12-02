package org.sivasakthi.oms.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sivasakthi.oms.dto.AgentDto;
import org.sivasakthi.oms.dto.CACreationDto;
import org.sivasakthi.oms.dto.CompanyAgentDto;
import org.sivasakthi.oms.dto.CompanyDto;
import org.sivasakthi.oms.service.AgentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/agents")
@Slf4j
@RequiredArgsConstructor
public class AgentController {
    private final AgentService agentService;

    @PostMapping
    public ResponseEntity<AgentDto> createAgent(@RequestParam String name) {
        log.info("AgentController:createAgent endpoint started with payload: {}", name);
        return ResponseEntity.status(HttpStatus.CREATED).body(agentService.createAgent(name));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AgentDto> updateAgent(@PathVariable long id, @RequestParam String name) {
        log.info("AgentController:updateAgent endpoint started with payload: {}", name);
        return ResponseEntity.ok(agentService.updateAgent(id, name));
    }

    @GetMapping
    public ResponseEntity<List<AgentDto>> getAgents() {
        log.info("AgentController:getAgents endpoint started");
        return ResponseEntity.ok(agentService.getAgents());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AgentDto> getAgentById(@PathVariable long id) {
        log.info("AgentController:getAgentById endpoint started with id: {}", id);
        return ResponseEntity.ok(agentService.getAgentDetails(id));
    }

    @GetMapping("/companies")
    public ResponseEntity<List<CompanyDto>> getCompanies() {
        log.info("AgentController:getCompanies endpoint started");
        return ResponseEntity.ok(agentService.getCompanies());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteAgentById(@PathVariable long id) {
        log.info("AgentController:deleteAgentById endpoint started with id: {}", id);
        return ResponseEntity.ok(agentService.deleteAgentById(id));
    }

    @PostMapping("/{id}/company-agent")
    public ResponseEntity<CompanyAgentDto> createCompanyAgent(@PathVariable long id,
                                                              @RequestBody CACreationDto companyAgent) {
        log.info("AgentController:createCompanyAgent endpoint started with payload: {}", companyAgent);
        return ResponseEntity.status(HttpStatus.CREATED).body(agentService.createCompanyAgent(id, companyAgent));
    }

    @GetMapping("/{id}/company-agent")
    public ResponseEntity<List<CompanyAgentDto>> getCompanyAgents(@PathVariable long id) {
        log.info("AgentController:getCompanyAgents endpoint started");
        return ResponseEntity.ok(agentService.getCompanyAgents(id));
    }

    @DeleteMapping("/{id}/company-agent/{companyId}")
    public ResponseEntity<String> deleteCompanyAgentById(@PathVariable long companyId) {
        log.info("AgentController:deleteCompanyAgentById endpoint started with id: {}", companyId);
        return ResponseEntity.ok(agentService.deleteCompanyAgent(companyId));
    }
}
