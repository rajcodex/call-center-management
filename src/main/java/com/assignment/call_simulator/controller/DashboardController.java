package com.assignment.call_simulator.controller;


import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.assignment.call_simulator.dto.webhook.DashboardSnapshot;
import com.assignment.call_simulator.service.DashboardQueryService;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardQueryService dashboardQueryService;

    public DashboardController(
            DashboardQueryService dashboardQueryService) {

        this.dashboardQueryService = dashboardQueryService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSnapshot> getDashboard(
            @RequestParam(name = "run_id") String runId) {

        return ResponseEntity.ok(
                dashboardQueryService.getDashboard(runId)
        );
    }

    @GetMapping("/dashboard/latest-run")
    public ResponseEntity<?> getLatestRunId() {

        String runId = dashboardQueryService.getLatestRunId();

        if (runId == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "No simulator run found"
                    ));
        }

        return ResponseEntity.ok(
                Map.of("runId", runId)
        );
    }
}
