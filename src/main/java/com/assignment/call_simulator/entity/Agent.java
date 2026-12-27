package com.assignment.call_simulator.entity;


import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "agents",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_run_agent",
            columnNames = {"run_id", "agent_id"}
        )
    }
)
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false)
    private String runId;

    @Column(name = "agent_id", nullable = false)
    private String agentId;

    private String name;

    private String status;

    @Column(name = "status_occurred_at", nullable = false)
    private Instant statusOccurredAt;

    protected Agent() {
    }

    public Agent(
            String runId,
            String agentId,
            String name,
            String status,
            Instant statusOccurredAt
    ) {
        this.runId = runId;
        this.agentId = agentId;
        this.name = name;
        this.status = status;
        this.statusOccurredAt = statusOccurredAt;
    }

    public Instant getStatusOccurredAt() {
        return statusOccurredAt;
    }

    public void updateStatus(
            String name,
            String status,
            Instant occurredAt
    ) {
        this.name = name;
        this.status = status;
        this.statusOccurredAt = occurredAt;
    }
    
    public String getName() {
        return name;
    }
}