package com.example.engineering.incidents;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class IncidentTest {
    @Test void newIncidentStartsOpenAndCapturesTimestamps() {
        var incident=new Incident("Latency","Elevated p99",Incident.Severity.SEV2,"checkout","dev@example.com",null);
        assertEquals(Incident.Status.OPEN,incident.getStatus());assertNotNull(incident.getCreatedAt());assertEquals(incident.getCreatedAt(),incident.getUpdatedAt());
    }
    @Test void updateChangesMutableFieldsAndUpdatedTimestamp() throws InterruptedException {
        var incident=new Incident("Latency","Elevated p99",Incident.Severity.SEV2,"checkout","dev@example.com",null);var created=incident.getCreatedAt();
        incident.update("Latency resolved","Recovered",Incident.Severity.SEV3,Incident.Status.RESOLVED,"checkout","oncall@example.com");
        assertEquals("Latency resolved",incident.getTitle());assertEquals(Incident.Status.RESOLVED,incident.getStatus());assertEquals("oncall@example.com",incident.getAssignedTo());assertFalse(incident.getUpdatedAt().isBefore(created));
    }
}
