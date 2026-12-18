package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Escalation {
    @Id @GeneratedValue public Long id;
    public Long customerId;
    public String conversationId;
    @Column(length = 1000) public String reason;
    public String status = "OPEN";
    public Instant createdAt = Instant.now();
}
