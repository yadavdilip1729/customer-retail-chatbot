package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class ReturnRequest {
    @Id @GeneratedValue public Long id;
    @Column(unique = true) public String orderNumber;
    public Long customerId;
    public String reason;
    public String status = "PENDING_APPROVAL"; // APPROVED or REJECTED by a human agent
    public Instant createdAt = Instant.now();
}
