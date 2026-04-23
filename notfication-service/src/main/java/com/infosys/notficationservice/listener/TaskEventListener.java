package com.infosys.notficationservice.listener;

import com.infosys.notficationservice.service.EmailService;
import com.infosys.notficationservice.events.TaskEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TaskEventListener {

    private final EmailService emailService;

    public TaskEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @KafkaListener(topics = "tasks.events", groupId = "notification-service-group")
    public void onTaskEvent(TaskEvent event) {
        System.out.println("📥 Received event from Kafka: " + event);

        String subject = "Task Event: " + event.getType();
        String body = "US ID: " + event.getUsId() +
                "\nTask ID: " + event.getTaskId() +
                "\nSummary: " + event.getSummary() +
                "\nTimestamp: " + event.getTimestamp();

        emailService.sendTaskHtmlEmail(
                "anjalisonavane07@gmail.com",
                subject,
                event.getSummary(),
                event.getPayload(),
                event
        );


    }
}
