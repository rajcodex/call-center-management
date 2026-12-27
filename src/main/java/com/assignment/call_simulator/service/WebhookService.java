
package com.assignment.call_simulator.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.assignment.call_simulator.dto.webhook.WebhookRequest;
import com.assignment.call_simulator.entity.Agent;
import com.assignment.call_simulator.entity.Call;
import com.assignment.call_simulator.exception.InvalidWebhookException;
import com.assignment.call_simulator.repository.AgentRepository;
import com.assignment.call_simulator.repository.CallRepository;

import tools.jackson.databind.ObjectMapper;

@Service
public class WebhookService {

    private static final Set<String> SUPPORTED_EVENTS = Set.of(
            "call.queued",
            "call.ringing",
            "call.answered",
            "call.ended",
            "agent.status_changed"
    );

    private final ObjectMapper objectMapper;
    private final SignatureService signatureService;
    private final JdbcTemplate jdbcTemplate;
    private final CallRepository callRepository;
    private final AgentRepository agentRepository;
    private final DashboardSseService dashboardSseService;

    public WebhookService(
            ObjectMapper objectMapper,
            SignatureService signatureService,
            JdbcTemplate jdbcTemplate,
            CallRepository callRepository,
            AgentRepository agentRepository,
            DashboardSseService dashboardSseService
    ) {
        this.objectMapper = objectMapper;
        this.signatureService = signatureService;
        this.jdbcTemplate = jdbcTemplate;
        this.callRepository = callRepository;
        this.agentRepository = agentRepository;
        this.dashboardSseService = dashboardSseService;
    }

    @Transactional
    public void processWebhook(byte[] rawBody, String signature) {

        // 1. Verify signature using the original request body.
        signatureService.verify(rawBody, signature);

        // 2. Parse JSON.
        WebhookRequest event;

        try {
            event = objectMapper.readValue(rawBody, WebhookRequest.class);
        } catch (Exception ex) {
            throw new InvalidWebhookException("Invalid JSON or timestamp");
        }

        if (event == null || isBlank(event.getType())) {
            throw new InvalidWebhookException("Event type is required");
        }

        // 3. Ignore unknown event types.
        if (!SUPPORTED_EVENTS.contains(event.getType())) {
            return;
        }

        // 4. Validate common fields and event-specific fields.
        validateCommonFields(event);
        validateEventFields(event);

        // 5. Atomically insert event.
        // A duplicate returns 0 and is ignored.
        int inserted = insertEventIfNew(event);

        if (inserted == 0) {
            return;
        }

        // 6. Process the event.
        switch (event.getType()) {

            case "call.queued":
                handleQueued(event);
                break;

            case "call.ringing":
                handleRinging(event);
                break;

            case "call.answered":
                handleAnswered(event);
                break;

            case "call.ended":
                handleEnded(event);
                break;

            case "agent.status_changed":
                handleAgentStatusChanged(event);
                break;

            default:
                // Already filtered above.
                break;
        }

        // 7. Notify SSE subscribers for this run.
        // DashboardSseService sends the update after DB commit.
        dashboardSseService.publishUpdate(event.getRunId());
    }

    private void validateCommonFields(WebhookRequest event) {

        if (isBlank(event.getEventId())) {
            throw new InvalidWebhookException("event_id is required");
        }

        if (isBlank(event.getRunId())) {
            throw new InvalidWebhookException("run_id is required");
        }

        if (event.getOccurredAt() == null) {
            throw new InvalidWebhookException("occurred_at is required");
        }
    }

    private void validateEventFields(WebhookRequest event) {

        switch (event.getType()) {

            case "call.queued":
                requireCallId(event);
                requireDataField(event, "from");
                requireDataField(event, "queue");
                break;

            case "call.ringing":
                requireCallId(event);
                break;

            case "call.answered":
                requireCallId(event);

                if (isBlank(event.getAgentId())) {
                    throw new InvalidWebhookException(
                            "agent_id is required for call.answered"
                    );
                }
                break;

            case "call.ended":
                requireCallId(event);

                String reason = getDataText(event, "reason");

                if (!"completed".equals(reason)
                        && !"abandoned".equals(reason)) {
                    throw new InvalidWebhookException(
                            "Invalid call.ended reason"
                    );
                }
                break;

            case "agent.status_changed":

                if (isBlank(event.getAgentId())) {
                    throw new InvalidWebhookException(
                            "agent_id is required"
                    );
                }

                requireDataField(event, "status");
                break;

            default:
                break;
        }
    }

    private void requireCallId(WebhookRequest event) {
        if (isBlank(event.getCallId())) {
            throw new InvalidWebhookException("call_id is required");
        }
    }

    private void requireDataField(WebhookRequest event, String field) {
        if (isBlank(getDataText(event, field))) {
            throw new InvalidWebhookException(
                    "data." + field + " is required"
            );
        }
    }

    private String getDataText(WebhookRequest event, String field) {
        if (event.getData() == null
                || event.getData().get(field) == null
                || event.getData().get(field).isNull()) {
            return null;
        }

        return event.getData().get(field).asText();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /*
     * INSERT IGNORE uses the unique (run_id, event_id) constraint.
     * It makes duplicate detection atomic, including concurrent deliveries.
     *
     * This table insert and the JPA changes below participate in the
     * same Spring transaction.
     */
    private int insertEventIfNew(WebhookRequest event) {

        String sql = """
                INSERT IGNORE INTO webhook_events
                (event_id, run_id, event_type, occurred_at, received_at)
                VALUES (?, ?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                event.getEventId(),
                event.getRunId(),
                event.getType(),
                Timestamp.from(event.getOccurredAt()),
                Timestamp.from(Instant.now())
        );
    }

    private Call getOrCreateCall(WebhookRequest event) {

        return callRepository
                .findByRunIdAndCallId(
                        event.getRunId(),
                        event.getCallId()
                )
                .orElseGet(() -> new Call(
                        event.getRunId(),
                        event.getCallId()
                ));
    }

    private Instant earlier(Instant existing, Instant incoming) {

        if (existing == null || incoming.isBefore(existing)) {
            return incoming;
        }

        return existing;
    }

    private void handleQueued(WebhookRequest event) {

        Call call = getOrCreateCall(event);

        Instant previousQueuedAt = call.getQueuedAt();
        Instant selectedQueuedAt = earlier(
                previousQueuedAt,
                event.getOccurredAt()
        );

        // Caller and queue belong to the selected earliest queue event.
        if (previousQueuedAt == null
                || selectedQueuedAt.equals(event.getOccurredAt())) {

            call.setCallerNumber(getDataText(event, "from"));
            call.setQueueName(getDataText(event, "queue"));
        }

        call.setQueuedAt(selectedQueuedAt);
        call.updateTimestamp();

        callRepository.save(call);
    }

    private void handleRinging(WebhookRequest event) {

        Call call = getOrCreateCall(event);

        call.setRingingAt(
                earlier(call.getRingingAt(), event.getOccurredAt())
        );

        // A ringing event may identify an agent, but an answer event
        // is authoritative for the agent who handled the call.
        if (call.getAgentId() == null && !isBlank(event.getAgentId())) {
            call.setAgentId(event.getAgentId());
        }

        call.updateTimestamp();

        callRepository.save(call);
    }

    private void handleAnswered(WebhookRequest event) {

        Call call = getOrCreateCall(event);

        Instant previousAnsweredAt = call.getAnsweredAt();
        Instant selectedAnsweredAt = earlier(
                previousAnsweredAt,
                event.getOccurredAt()
        );

        // Keep the agent associated with the earliest answer event.
        if (previousAnsweredAt == null
                || selectedAnsweredAt.equals(event.getOccurredAt())) {
            call.setAgentId(event.getAgentId());
        }

        call.setAnsweredAt(selectedAnsweredAt);
        call.updateTimestamp();

        callRepository.save(call);
    }

    private void handleEnded(WebhookRequest event) {

        Call call = getOrCreateCall(event);

        Instant previousEndedAt = call.getEndedAt();
        Instant selectedEndedAt = earlier(
                previousEndedAt,
                event.getOccurredAt()
        );

        // Keep the reason belonging to the selected earliest end event.
        if (previousEndedAt == null
                || selectedEndedAt.equals(event.getOccurredAt())) {

            call.setEndReason(getDataText(event, "reason"));
        }

        call.setEndedAt(selectedEndedAt);
        call.updateTimestamp();

        callRepository.save(call);
    }

    private void handleAgentStatusChanged(WebhookRequest event) {

        String runId = event.getRunId();
        String agentId = event.getAgentId();
        String status = getDataText(event, "status");
        String name = getDataText(event, "name");
        Instant occurredAt = event.getOccurredAt();

        Agent agent = agentRepository
                .findByRunIdAndAgentId(runId, agentId)
                .orElse(null);

        if (agent == null) {

            agentRepository.save(
                    new Agent(
                            runId,
                            agentId,
                            name,
                            status,
                            occurredAt
                    )
            );

            return;
        }

        // Status is based on event time, not webhook arrival order.
        if (!occurredAt.isBefore(agent.getStatusOccurredAt())) {

            agent.updateStatus(
                    name != null ? name : agent.getName(),
                    status,
                    occurredAt
            );

            agentRepository.save(agent);
        }
    }
}
