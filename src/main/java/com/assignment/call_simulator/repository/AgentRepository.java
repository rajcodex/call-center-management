package com.assignment.call_simulator.repository;


import com.assignment.call_simulator.entity.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    Optional<Agent> findByRunIdAndAgentId(
            String runId,
            String agentId
    );
}