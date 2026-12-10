package com.example.engineering.incidents;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "incidents", indexes = {@Index(name = "idx_incidents_status_created", columnList = "status,created_at"), @Index(name = "idx_incidents_service", columnList = "service_name")})
public class Incident {
    public enum Severity {SEV1, SEV2, SEV3, SEV4}

    public enum Status {OPEN, INVESTIGATING, MITIGATED, RESOLVED}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, columnDefinition = "text")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Severity severity;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private Status status;
    @Column(name = "service_name", nullable = false, length = 120)
    private String serviceName;
    @Column(name = "created_by", nullable = false)
    private String createdBy;
    @Column(name = "assigned_to")
    private String assignedTo;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Incident() {
    }

    public Incident(String title, String description, Severity severity, String serviceName, String createdBy, String assignedTo) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.status = Status.OPEN;
        this.serviceName = serviceName;
        this.createdBy = createdBy;
        this.assignedTo = assignedTo;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void update(String title, String description, Severity severity, Status status, String serviceName, String assignedTo) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.status = status;
        this.serviceName = serviceName;
        this.assignedTo = assignedTo;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Severity getSeverity() {
        return severity;
    }

    public Status getStatus() {
        return status;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
