package com.retail.chatbot.domain;

import jakarta.persistence.*;

@Entity
public class Faq {
    @Id @GeneratedValue public Long id;
    public String topic;
    public String question;
    @Column(length = 1000) public String answer;
}
