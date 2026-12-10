package com.example.engineering.incidents;

import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import com.example.engineering.events.OutboxEvent;
import com.example.engineering.events.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {
    private final IncidentRepository incidents;
    private final OutboxRepository outbox;
    private final ObjectMapper json;

    public IncidentController(IncidentRepository incidents, OutboxRepository outbox, ObjectMapper json) {
        this.incidents = incidents;
        this.outbox = outbox;
        this.json = json;
    }

    public record IncidentRequest(@NotBlank @Size(max = 200) String title,
                                  @NotBlank @Size(max = 20000) String description, @NotNull Incident.Severity severity,
                                  @NotBlank @Size(max = 120) String serviceName, @Size(max = 320) String assignedTo,
                                  Incident.Status status) {
    }

    @PostMapping
    @Transactional
    @CacheEvict(value = "incident-search", allEntries = true)
    public Incident create(@Valid @RequestBody IncidentRequest r, @AuthenticationPrincipal Jwt jwt) {
        var i = incidents.save(new Incident(r.title(), r.description(), r.severity(), r.serviceName(), jwt.getClaimAsString("email"), r.assignedTo()));
        outbox.save(new OutboxEvent("incident", i.getId(), "IncidentCreatedEvent", json.valueToTree(i)));
        return i;
    }

    @GetMapping
    @Cacheable(value = "incident-search", key = "#pageable.toString()")
    public Page<Incident> list(@PageableDefault(size = 20, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        return incidents.findAll(pageable);
    }

    @GetMapping("/{id}")
    @Cacheable(value = "incident-details", key = "#id")
    public Incident get(@PathVariable UUID id) {
        return incidents.findById(id).orElseThrow(() -> new java.util.NoSuchElementException());
    }

    @PutMapping("/{id}")
    @Transactional
    @CacheEvict(value = {"incident-details", "incident-search"}, allEntries = true)
    public Incident update(@PathVariable UUID id, @Valid @RequestBody IncidentRequest r) {
        var i = incidents.findById(id).orElseThrow(() -> new java.util.NoSuchElementException());
        i.update(r.title(), r.description(), r.severity(), r.status() == null ? i.getStatus() : r.status(), r.serviceName(), r.assignedTo());
        var saved = incidents.save(i);
        outbox.save(new OutboxEvent("incident", saved.getId(), "IncidentUpdatedEvent", json.valueToTree(saved)));
        return saved;
    }

    @DeleteMapping("/{id}")
    @CacheEvict(value = {"incident-details", "incident-search"}, allEntries = true)
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable UUID id) {
        if (!incidents.existsById(id)) throw new java.util.NoSuchElementException();
        incidents.deleteById(id);
    }
}
