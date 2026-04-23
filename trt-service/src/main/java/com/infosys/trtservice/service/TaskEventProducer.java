package com.infosys.trtservice.service;

import com.infosys.trtservice.events.TaskEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class TaskEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String TOPIC = "tasks.events";

    public TaskEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishTaskEvent(TaskEvent event) {
        String key = event.getUsId() != null ? event.getUsId() : event.getTaskId();
        kafkaTemplate.send(TOPIC, key, event);
        System.out.println("✅ Sent event to Kafka: " + event);
    }
}
