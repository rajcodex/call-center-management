package com.assignment.call_simulator.controller;

import com.assignment.call_simulator.dto.webhook.StatsResponse;
import com.assignment.call_simulator.exception.InvalidWebhookException;
import com.assignment.call_simulator.service.StatsService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/stats")
    public ResponseEntity<StatsResponse> getStats(
            @RequestParam(name = "run_id") String runId
    ) {

        if (runId == null || runId.isBlank()) {
            throw new InvalidWebhookException(
                    "run_id is required"
            );
        }

        StatsResponse response = statsService.getStats(runId);

        return ResponseEntity.ok(response);
    }
}
