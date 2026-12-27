package com.assignment.call_simulator.service;

import com.assignment.call_simulator.dto.webhook.StatsResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentMap;

@Service
public class DashboardSseService {

    private final StatsService statsService;

    // run_id -> connected dashboard clients
    private final ConcurrentMap<String, CopyOnWriteArrayList<SseEmitter>>
            connections = new ConcurrentHashMap<>();

    public DashboardSseService(StatsService statsService) {
        this.statsService = statsService;
    }

    // Called when a dashboard connects
    public SseEmitter subscribe(String runId) {

        // 0L means no server-side timeout
        SseEmitter emitter = new SseEmitter(0L);

        connections.computeIfAbsent(
                runId,
                key -> new CopyOnWriteArrayList<>()
        ).add(emitter);

        // Remove connection when dashboard disconnects
        emitter.onCompletion(() -> removeConnection(runId, emitter));

        emitter.onTimeout(() -> {
            emitter.complete();
            removeConnection(runId, emitter);
        });

        emitter.onError(error -> removeConnection(runId, emitter));

        // Send current statistics immediately
        sendStats(runId, emitter);

        return emitter;
    }

    // Called whenever a valid webhook changes the data
    public void publishUpdate(String runId) {

        Runnable task = () -> sendUpdateToSubscribers(runId);

        // If webhook processing is transactional,
        // send updates only after the database transaction commits.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            task.run();
                        }
                    }
            );

        } else {
            task.run();
        }
    }

    private void sendUpdateToSubscribers(String runId) {

        CopyOnWriteArrayList<SseEmitter> emitters =
                connections.get(runId);

        if (emitters == null || emitters.isEmpty()) {
            return;
        }

        for (SseEmitter emitter : emitters) {
            sendStats(runId, emitter);
        }
    }

    private void sendStats(String runId, SseEmitter emitter) {

        try {
            StatsResponse stats = statsService.getStats(runId);

            emitter.send(
                    SseEmitter.event()
                            .name("stats")
                            .data(stats)
            );

        } catch (IOException | IllegalStateException exception) {

            removeConnection(runId, emitter);
            emitter.complete();
        }
    }

    private void removeConnection(String runId, SseEmitter emitter) {

        CopyOnWriteArrayList<SseEmitter> emitters =
                connections.get(runId);

        if (emitters != null) {
            emitters.remove(emitter);

            if (emitters.isEmpty()) {
                connections.remove(runId, emitters);
            }
        }
    }
}
