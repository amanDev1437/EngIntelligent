package com.example.engineering.events;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {
    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;

    public OutboxPublisher(OutboxRepository outbox, KafkaTemplate<String, String> kafka) {
        this.outbox = outbox;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${OUTBOX_POLL_MS:1000}")
    @Transactional
    public void publish() {
        for (var event : outbox.lockPending())
            try {
                kafka.send("incident-events", event.getId().toString(), event.getPayload().toString()).get();
                event.markPublished();
            } catch (Exception e) {
                break;
            }
    }
}
