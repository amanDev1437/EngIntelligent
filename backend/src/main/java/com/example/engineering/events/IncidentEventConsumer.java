package com.example.engineering.events;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.apache.kafka.clients.consumer.ConsumerRecord;

@Component
public class IncidentEventConsumer {
    private final JdbcTemplate db;

    public IncidentEventConsumer(JdbcTemplate db) {
        this.db = db;
    }

    @RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0, maxDelay = 10000), dltTopicSuffix = "-dlt")
    @KafkaListener(topics = "incident-events", groupId = "engineering-intelligence")
    public void consume(ConsumerRecord<String, String> record) {
        db.update("INSERT INTO processed_events(event_id) VALUES (?) ON CONFLICT DO NOTHING", java.util.UUID.fromString(record.key()));
    }

    @KafkaListener(topics = "incident-events-dlt", groupId = "engineering-intelligence-dlt")
    public void deadLetter(String event) { /* Route DLT records into alerting and operator replay workflow. */ }
}
