package com.assignment.call_simulator.controller;


import com.assignment.call_simulator.service.WebhookService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/calls")
    public ResponseEntity<Void> receiveWebhook(
            @RequestBody byte[] rawBody,
            @RequestHeader(
                    value = "X-Signature",
                    required = false
            ) String signature
    ) {

        webhookService.processWebhook(rawBody, signature);

        return ResponseEntity.ok().build();
    }
}