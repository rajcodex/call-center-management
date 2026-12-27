package com.assignment.call_simulator.service;


import com.assignment.call_simulator.dto.webhook.AgentStatsResponse;
import com.assignment.call_simulator.dto.webhook.StatsResponse;
import com.assignment.call_simulator.entity.Agent;
import com.assignment.call_simulator.entity.Call;
import com.assignment.call_simulator.repository.AgentRepository;
import com.assignment.call_simulator.repository.CallRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

@Service
public class StatsService {

    private final CallRepository callRepository;
    private final AgentRepository agentRepository;

    public StatsService(
            CallRepository callRepository,
            AgentRepository agentRepository
    ) {
        this.callRepository = callRepository;
        this.agentRepository = agentRepository;
    }

    @Transactional(readOnly = true)
    public StatsResponse getStats(String runId) {

        // 1. Fetch calls and agents for this run only.
        List<Call> calls = callRepository.findAllByRunId(runId);

        List<Agent> agents = agentRepository.findAllByRunId(runId);

        // 2. Initialize call metrics.
        int totalCalls = calls.size();
        int answered = 0;
        int abandoned = 0;
        int inProgress = 0;
        int waiting = 0;

        // 3. Initialize average wait calculations.
        BigDecimal totalWaitSeconds = BigDecimal.ZERO;
        int eligibleWaitCount = 0;

        // 4. Initialize SLA calculations.
        int answeredWithinSla = 0;

        // 5. Process every call.
        for (Call call : calls) {

            boolean isAnswered = call.getAnsweredAt() != null;
            boolean isEnded = call.getEndedAt() != null;

            if (isAnswered) {
                answered++;
            }

            if ("abandoned".equalsIgnoreCase(call.getEndReason())
                    && !isAnswered) {
                abandoned++;
            }

            if (isAnswered && !isEnded) {
                inProgress++;
            }

            if (!isAnswered && !isEnded) {
                waiting++;
            }

            // Average wait and SLA are calculated only for answered
            // calls having a queue timestamp.
            if (isAnswered && call.getQueuedAt() != null) {

                Duration wait = Duration.between(
                        call.getQueuedAt(),
                        call.getAnsweredAt()
                );

                BigDecimal waitSeconds = BigDecimal.valueOf(
                        wait.getSeconds()
                ).add(
                        BigDecimal.valueOf(wait.getNano(), 9)
                );

                totalWaitSeconds = totalWaitSeconds.add(waitSeconds);

                eligibleWaitCount++;

                // Exactly 20 seconds also qualifies.
                if (wait.compareTo(Duration.ofSeconds(20)) <= 0) {
                    answeredWithinSla++;
                }
            }
        }

        // 6. Calculate average wait.
        BigDecimal avgWaitSeconds = BigDecimal.ZERO;

        if (eligibleWaitCount > 0) {

            avgWaitSeconds = totalWaitSeconds.divide(
                    BigDecimal.valueOf(eligibleWaitCount),
                    1,
                    RoundingMode.HALF_UP
            );
        }

        // 7. Calculate SLA percentage.
        BigDecimal slaPercent = BigDecimal.ZERO;

        int slaDenominator = answered + abandoned;

        if (slaDenominator > 0) {

            slaPercent = BigDecimal.valueOf(answeredWithinSla)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            BigDecimal.valueOf(slaDenominator),
                            1,
                            RoundingMode.HALF_UP
                    );
        }

        // 8. Calculate agent status counts.
        int available = 0;
        int onCall = 0;
        int onBreak = 0;
        int offline = 0;

        for (Agent agent : agents) {

            if (agent.getStatus() == null) {
                continue;
            }

            String status = agent.getStatus()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            switch (status) {

                case "available":
                    available++;
                    break;

                case "on_call":
                    onCall++;
                    break;

                case "break":
                    onBreak++;
                    break;

                case "offline":
                    offline++;
                    break;

                default:
                    // Ignore unknown statuses.
                    break;
            }
        }

        // 9. Construct the response.
        AgentStatsResponse agentStats = new AgentStatsResponse(
                available,
                onCall,
                onBreak,
                offline
        );

        return new StatsResponse(
                totalCalls,
                answered,
                abandoned,
                inProgress,
                waiting,
                avgWaitSeconds,
                slaPercent,
                agentStats
        );
    }
}
