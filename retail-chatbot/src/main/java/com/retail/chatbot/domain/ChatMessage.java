package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class ChatMessage {
    @Id @GeneratedValue public Long id;
    public String conversationId;
    public Long customerId;
    public String role; // user or assistant
    @Column(length = 4000) public String content;
    public String intent;
    public Instant createdAt = Instant.now();
}
