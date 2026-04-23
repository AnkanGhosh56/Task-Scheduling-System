package com.infosys.notficationservice;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EmailLogRepository extends MongoRepository<EmailLog, String> {
    
    List<EmailLog> findByRecipientEmail(String recipientEmail);
    List<EmailLog> findBySentAtBetween(LocalDateTime startDate, LocalDateTime endDate);
    List<EmailLog> findByStatus(String status);
}