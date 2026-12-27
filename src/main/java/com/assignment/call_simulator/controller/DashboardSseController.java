package com.assignment.call_simulator.controller;



import com.assignment.call_simulator.service.DashboardSseService;
import com.assignment.call_simulator.exception.InvalidWebhookException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
public class DashboardSseController {

    private final DashboardSseService dashboardSseService;

    public DashboardSseController(
            DashboardSseService dashboardSseService) {
        this.dashboardSseService = dashboardSseService;
    }

    @GetMapping(
            value = "/stats/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public SseEmitter streamStats(
            @RequestParam(name = "run_id") String runId) {

        if (runId == null || runId.isBlank()) {
            throw new InvalidWebhookException("run_id is required");
        }

        return dashboardSseService.subscribe(runId);
    }
}
