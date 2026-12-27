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

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getRunId() {
		return runId;
	}

	public void setRunId(String runId) {
		this.runId = runId;
	}

	public String getAgentId() {
		return agentId;
	}

	public void setAgentId(String agentId) {
		this.agentId = agentId;
	}

	public void setName(String name) {
		this.name = name;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public void setStatusOccurredAt(Instant statusOccurredAt) {
		this.statusOccurredAt = statusOccurredAt;
	}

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
    
    public String getStatus() {
        return status;
    }
}