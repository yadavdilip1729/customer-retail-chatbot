package com.retail.chatbot.web;

import com.retail.chatbot.service.OrderService;
import com.retail.chatbot.service.SupportService;
import com.retail.chatbot.web.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Live-agent console APIs (role AGENT only). */
@RestController
@RequestMapping("/api/agent")
public class AgentController {
    private final SupportService support;
    private final OrderService orders;

    public AgentController(SupportService support, OrderService orders) {
        this.support = support;
        this.orders = orders;
    }

    @GetMapping("/escalations")
    public List<EscalationResponse> escalations() {
        return support.openEscalations();
    }

    @GetMapping("/returns")
    public List<ReturnResponse> returns() {
        return orders.pendingReturns();
    }

    @PostMapping("/returns/{id}/decision")
    public ReturnResponse decide(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id,
                                 @Valid @RequestBody ReturnDecision decision) {
        return orders.decide(CustomerController.id(jwt), id, decision.approve());
    }

    @GetMapping("/metrics")
    public Metrics metrics() {
        return support.metrics();
    }
}
