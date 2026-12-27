package com.assignment.call_simulator.entity;


import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "webhook_events",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_run_event",
            columnNames = {"run_id", "event_id"}
        )
    }
)
public class WebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "run_id", nullable = false)
    private String runId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected WebhookEvent() {
    }

    public WebhookEvent(
            String eventId,
            String runId,
            String eventType,
            Instant occurredAt
    ) {
        this.eventId = eventId;
        this.runId = runId;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
        this.receivedAt = Instant.now();
    }
}