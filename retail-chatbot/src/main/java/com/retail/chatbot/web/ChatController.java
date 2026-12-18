package com.retail.chatbot.web;

import com.retail.chatbot.chat.ChatService;
import com.retail.chatbot.chat.PiiRedactor;
import com.retail.chatbot.service.CustomerService;
import com.retail.chatbot.service.SupportService;
import com.retail.chatbot.web.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chat;
    private final SupportService support;
    private final CustomerService customers;

    public ChatController(ChatService chat, SupportService support, CustomerService customers) {
        this.chat = chat;
        this.support = support;
        this.customers = customers;
    }

    @PostMapping
    public ChatResponse send(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
        return chat.chat(CustomerController.id(jwt), request);
    }

    @GetMapping("/{conversationId}")
    public List<MessageResponse> history(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable("conversationId") String conversationId) {
        return chat.history(CustomerController.id(jwt), conversationId);
    }

    /** Works even when the LLM is down. */
    @PostMapping("/escalations")
    @ResponseStatus(HttpStatus.CREATED)
    public EscalationResponse escalate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EscalationRequest r) {
        Long id = CustomerController.id(jwt);
        customers.get(id);
        return support.escalate(id, r.conversationId(), PiiRedactor.redact(r.reason()));
    }

    @PostMapping("/feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void feedback(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody FeedbackRequest request) {
        Long id = CustomerController.id(jwt);
        customers.get(id);
        support.feedback(id, request);
    }
}
