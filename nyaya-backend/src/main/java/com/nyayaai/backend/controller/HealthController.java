package com.nyayaai.backend.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check controller to verify that Phase 1 Spring Boot setup
 * starts and serves REST JSON responses properly.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Value("${spring.application.name:nyaya-backend}")
    private String applicationName;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getHealthStatus() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "UP");
        response.put("service", applicationName);
        response.put("phase", "Phase 1 - Spring Boot Foundation");
        response.put("javaVersion", System.getProperty("java.version"));
        response.put("timestamp", Instant.now().toString());
        response.put("disclaimer", "NYAYA AI provides legal information for awareness and is not a substitute for advice from a qualified lawyer.");
        return ResponseEntity.ok(response);
    }
}
