package com.infosys.notficationservice.service;

import com.infosys.notficationservice.EmailLog;
import com.infosys.notficationservice.events.TaskEvent;
import com.infosys.notficationservice.EmailLogRepository;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogRepository;

    public EmailService(JavaMailSender mailSender, EmailLogRepository emailLogRepository) {
        this.mailSender = mailSender;
        this.emailLogRepository = emailLogRepository;
    }

    public void sendSimpleEmail(String to, String subject, String text) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom("anjalisonavane10@gmail.com");
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(text);
            mailSender.send(msg);

            emailLogRepository.save(new EmailLog(to, subject, LocalDateTime.now(), "SUCCESS"));
            System.out.println("📩 Simple email sent successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            EmailLog log = new EmailLog(to, subject, LocalDateTime.now(), "FAILED");
            log.setErrorMessage(e.getMessage());
            emailLogRepository.save(log);
            System.err.println("❌ Failed to send simple email: " + e.getMessage());
        }
    }

    public void sendTaskHtmlEmail(String to, String subject, String summary, Map<String, Object> payload, TaskEvent event) {
        LocalDateTime sentAt = LocalDateTime.now();

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setFrom("anjalisonavane10@gmail.com");
            helper.setTo(to);
            helper.setSubject(subject);

            String htmlTemplate = new String(
                    Objects.requireNonNull(getClass().getResourceAsStream("/templates/task-event-template.html"))
                            .readAllBytes(),
                    StandardCharsets.UTF_8
            );

            htmlTemplate = htmlTemplate
                    .replace("{{eventType}}", event != null && event.getType() != null ? event.getType().toString() : "N/A")
                    .replace("{{usId}}", event != null && event.getUsId() != null ? event.getUsId() : "N/A")
                    .replace("{{taskId}}", event != null && event.getTaskId() != null ? event.getTaskId() : "N/A")
                    .replace("{{summary}}", summary != null ? summary : "N/A")
                    .replace("{{payload}}", payload != null ? payload.toString() : "No details provided")
                    .replace("{{timestamp}}", sentAt != null ? sentAt.toString() : "N/A");


            helper.setText(htmlTemplate, true);
            mailSender.send(message);

            emailLogRepository.save(new EmailLog(to, subject, sentAt, "SUCCESS"));
            System.out.println("📩 Dynamic HTML email sent successfully!");
        } catch (Exception e) {
            EmailLog log = new EmailLog(to, subject, sentAt, "FAILED");
            log.setErrorMessage(e.getMessage());
            emailLogRepository.save(log);
            System.err.println("❌ Failed to send dynamic HTML email: " + e.getMessage());
        }
    }

}
