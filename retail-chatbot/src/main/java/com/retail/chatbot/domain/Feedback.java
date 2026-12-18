package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Feedback {
    @Id @GeneratedValue public Long id;
    public Long customerId;
    public String conversationId;
    public boolean helpful;
    @Column(length = 500) public String comment;
    public Instant createdAt = Instant.now();
}
