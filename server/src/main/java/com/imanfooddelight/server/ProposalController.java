package com.imanfooddelight.server;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import jakarta.validation.Valid;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api")
public class ProposalController {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    // Formspree form ID is supplied via environment variable so no secret lives in the repo
    private final String formspreeFormId;

    // Simple in-memory rate limiter: at most 5 submissions per email per hour
    private final Map<String, Window> rateLimits = new HashMap<>();

    private record Window(long count, long resetAt) {}

    public ProposalController(ObjectMapper objectMapper,
            @Value("${formspree.form-id:}") String formspreeFormId) {
        this.objectMapper = objectMapper;
        this.formspreeFormId = formspreeFormId;
        this.restClient = RestClient.builder()
                .baseUrl("https://formspree.io")
                .requestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory(
                        java.net.http.HttpClient.newBuilder()
                                .connectTimeout(Duration.ofSeconds(5))
                                .build()))
                .build();
    }

    @PostMapping("/proposals")
    public ResponseEntity<?> submitProposal(@Valid @RequestBody ProposalRequest request) {
        if (!rateLimitAllows(request.email())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many submissions. Please try again later."));
        }

        if (formspreeFormId == null || formspreeFormId.isBlank()) {
            // Formspree not configured yet: accept and log, so the site is demoable
            System.out.println("[PROPOSAL] (formspree not configured) from " + request.name()
                    + " <" + request.email() + "> [" + request.category() + "]: " + request.message());
            return ResponseEntity.ok(Map.of("status", "received"));
        }

        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("name", request.name());
        payload.put("email", request.email());
        if (request.category() != null && !request.category().isBlank()) {
            payload.put("category", request.category());
        }
        payload.put("message", request.message());

        try {
            String response = restClient.post()
                    .uri("/forms/{id}/submission", formspreeFormId)
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            JsonNode node = response == null ? null : objectMapper.readTree(response);
            String status = node == null ? "ok" : node.path("status").asText("ok");
            return ResponseEntity.ok(Map.of("status", status));
        } catch (Exception e) {
            // Forwarded email failed on Formspree's side; fail closed so the visitor can retry
            System.err.println("[PROPOSAL] Formspree forward failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Could not submit right now. Please try again."));
        }
    }

    private synchronized boolean rateLimitAllows(String email) {
        long now = System.currentTimeMillis();
        Window w = rateLimits.get(email);
        if (w == null || now >= w.resetAt()) {
            rateLimits.put(email, new Window(1, now + Duration.ofHours(1).toMillis()));
            return true;
        }
        if (w.count() >= 5) {
            return false;
        }
        rateLimits.put(email, new Window(w.count() + 1, w.resetAt()));
        return true;
    }
}
