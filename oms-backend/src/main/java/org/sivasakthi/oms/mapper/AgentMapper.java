package org.sivasakthi.oms.mapper;

import org.sivasakthi.oms.dto.AgentDto;
import org.sivasakthi.oms.entity.Agent;

public class AgentMapper {

    public static AgentDto toDto(Agent agent) {
        AgentDto agentDto = new AgentDto();
        agentDto.setId(agent.getId());
        agentDto.setName(agent.getName());
        return agentDto;
    }
}
