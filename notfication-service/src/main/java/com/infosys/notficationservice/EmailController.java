package com.infosys.notficationservice;

import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Objects;

@RestController
public class EmailController {

    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogRepository;

    public EmailController(JavaMailSender mailSender, EmailLogRepository emailLogRepository) {
        this.mailSender = mailSender;
        this.emailLogRepository = emailLogRepository;
    }



    @RequestMapping("/send-email")
    public String sendEmail() {
        try {
            SimpleMailMessage message = new SimpleMailMessage();

            message.setFrom("anjalisonavane10@gmail.com");
            message.setTo("anjalisonavane07@gmail.com");
            message.setSubject("Simple test email from GC!");
            message.setText("This is a sample email body for my first email!");

            mailSender.send(message);
            return "success!";
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    @RequestMapping("/send-html-email")
    public String sendHtmlEmail() {
        String recipientEmail = "anjalisonavane07@gmail.com";
        String subject = "Agile Sheet Delivery | From Infosys_Intern";
        LocalDateTime sentAt = LocalDateTime.now();

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setFrom("anjalisonavane10@gmail.com");
            helper.setTo(recipientEmail);
            helper.setSubject(subject);

            try (var inputStream = Objects.requireNonNull(EmailController.class.getResourceAsStream("/templates/task-event-template.html"))) {
                helper.setText(
                        new String(inputStream.readAllBytes(), StandardCharsets.UTF_8),
                        true
                );
            }
            helper.addInline("logo2.png", new File("logo2.png"));
            helper.addAttachment("Agile_Template_v0.1.xlsx", new File("Agile_Template_v0.1.xlsx"));

            mailSender.send(message);

            // Log successful email send to MongoDB
            EmailLog emailLog = new EmailLog(recipientEmail, subject, sentAt, "SUCCESS");
            emailLogRepository.save(emailLog);

            return "Email sent successfully and logged to database!";
        } catch (Exception e) {
            // Log failed email send to MongoDB
            EmailLog emailLog = new EmailLog(recipientEmail, subject, sentAt, "FAILED");
            emailLog.setErrorMessage(e.getMessage());
            emailLogRepository.save(emailLog);

            return "Email failed: " + e.getMessage();
        }
    }

    @RequestMapping("/email-logs")
    public java.util.List<EmailLog> getEmailLogs() {
        return emailLogRepository.findAll();
    }
}


