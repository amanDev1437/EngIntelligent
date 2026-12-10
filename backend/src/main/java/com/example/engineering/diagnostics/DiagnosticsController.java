package com.example.engineering.diagnostics;

import java.time.Instant;
import java.util.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/diagnostics")
public class DiagnosticsController {
    private static final Logger log = LoggerFactory.getLogger(DiagnosticsController.class);
    private final JdbcTemplate db;

    public DiagnosticsController(JdbcTemplate db) {
        this.db = db;
    }

    private Map<String, Object> audit(Jwt actor, String tool) {
        String at = Instant.now().toString();
        log.info("diagnostic.audit actor={} tool={} at={}", actor.getClaimAsString("email"), tool, at);
        return Map.of("actor", actor.getClaimAsString("email"), "tool", tool, "at", at);
    }

    @GetMapping("/incidents/{id}")
    public Map<String, Object> incident(@PathVariable UUID id, @AuthenticationPrincipal Jwt actor) {
        var rows = db.queryForList("SELECT id,title,severity,status,service_name,created_at,updated_at FROM incidents WHERE id=?", id);
        if (rows.isEmpty()) throw new NoSuchElementException();
        return Map.of("audit", audit(actor, "GetIncidentDetails"), "result", rows.get(0));
    }

    @GetMapping("/recent-events")
    public Map<String, Object> recent(@AuthenticationPrincipal Jwt actor) {
        var rows = db.queryForList("SELECT id,event_type,aggregate_id,created_at,published_at FROM outbox_events ORDER BY created_at DESC LIMIT 50");
        return Map.of("audit", audit(actor, "GetRecentEvents"), "result", rows);
    }

    @GetMapping("/service-health")
    public Map<String, Object> health(@RequestParam String service, @AuthenticationPrincipal Jwt actor) {
        if (!service.matches("[A-Za-z0-9._-]{1,120}")) throw new IllegalArgumentException("Invalid service name");
        long open = db.queryForObject("SELECT count(*) FROM incidents WHERE service_name=? AND status <> 'RESOLVED'", Long.class, service);
        return Map.of("audit", audit(actor, "CheckServiceHealth"), "result", Map.of("service", service, "openIncidents", open, "status", open > 0 ? "ATTENTION" : "NO_OPEN_INCIDENTS"));
    }
}
