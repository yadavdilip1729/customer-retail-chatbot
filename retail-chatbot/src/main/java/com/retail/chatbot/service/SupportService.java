package com.retail.chatbot.service;

import com.retail.chatbot.domain.Escalation;
import com.retail.chatbot.domain.Feedback;
import com.retail.chatbot.repository.Repositories.*;
import com.retail.chatbot.web.ApiException;
import com.retail.chatbot.web.Dtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;

/** FAQs, live-agent escalation, feedback and demo metrics. */
@Service
public class SupportService {
    private final Faqs faqs;
    private final Escalations escalations;
    private final Feedbacks feedbacks;
    private final Messages messages;

    public SupportService(Faqs faqs, Escalations escalations, Feedbacks feedbacks, Messages messages) {
        this.faqs = faqs;
        this.escalations = escalations;
        this.feedbacks = feedbacks;
        this.messages = messages;
    }

    public List<FaqResponse> faqs() {
        return faqs.findAll().stream().map(FaqResponse::of).toList();
    }

    public EscalationResponse escalate(Long customerId, String conversationId, String reason) {
        Escalation e = new Escalation();
        e.customerId = customerId;
        e.conversationId = conversationId;
        e.reason = reason.length() > 1000 ? reason.substring(0, 1000) : reason;
        return EscalationResponse.of(escalations.save(e));
    }

    public List<EscalationResponse> openEscalations() {
        return escalations.findAll().stream().filter(e -> "OPEN".equals(e.status)).map(EscalationResponse::of).toList();
    }

    public void feedback(Long customerId, FeedbackRequest r) {
        if (messages.findByConversationIdAndCustomerIdOrderById(r.conversationId(), customerId).isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Conversation not found");
        }
        Feedback f = new Feedback();
        f.customerId = customerId;
        f.conversationId = r.conversationId();
        f.helpful = r.helpful();
        f.comment = r.comment();
        feedbacks.save(f);
    }

    public Metrics metrics() {
        long total = messages.countConversations();
        long escalated = escalations.countEscalatedConversations();
        double resolution = total == 0 ? 0 : Math.round((total - escalated) * 1000.0 / total) / 10.0;
        return new Metrics(total, escalated, resolution,
                feedbacks.countByHelpful(true), feedbacks.countByHelpful(false));
    }
}
