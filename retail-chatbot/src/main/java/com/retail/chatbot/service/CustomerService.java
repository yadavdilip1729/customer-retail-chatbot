package com.retail.chatbot.service;

import com.retail.chatbot.domain.Customer;
import com.retail.chatbot.repository.Repositories.*;
import com.retail.chatbot.web.ApiException;
import com.retail.chatbot.web.Dtos.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** Profile, preferences and GDPR rights. Stands in for the internal CRM (mocked with H2). */
@Service
@Transactional
public class CustomerService {
    private static final Logger audit = LoggerFactory.getLogger("audit");

    private final Customers customers;
    private final Orders orders;
    private final Messages messages;
    private final Escalations escalations;
    private final Feedbacks feedbacks;

    public CustomerService(Customers customers, Orders orders, Messages messages, Escalations escalations,
                           Feedbacks feedbacks) {
        this.customers = customers;
        this.orders = orders;
        this.messages = messages;
        this.escalations = escalations;
        this.feedbacks = feedbacks;
    }

    /** A token for an erased account stops working here. */
    public Customer get(Long id) {
        return customers.findById(id).filter(c -> c.active)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is not active"));
    }

    public Preferences updatePreferences(Long id, Preferences p) {
        Customer c = get(id);
        c.preferredCategories = p.preferredCategories() == null ? new LinkedHashSet<>()
                : new LinkedHashSet<>(p.preferredCategories());
        c.preferredBrands = p.preferredBrands() == null ? new LinkedHashSet<>()
                : new LinkedHashSet<>(p.preferredBrands());
        c.maxBudget = p.maxBudget();
        return Preferences.of(c);
    }

    public CustomerResponse updateConsent(Long id, boolean consent) {
        Customer c = get(id);
        c.personalizationConsent = consent;
        c.consentUpdatedAt = Instant.now();
        audit.info("consent customer={} personalization={}", id, consent);
        return CustomerResponse.of(c);
    }

    /** GDPR right of access. */
    public Map<String, Object> export(Long id) {
        Customer c = get(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("profile", CustomerResponse.of(c));
        data.put("preferences", Preferences.of(c));
        data.put("orders", orders.findByCustomerIdOrderByOrderDateDesc(id).stream().map(OrderResponse::of).toList());
        data.put("chatMessages", messages.findByCustomerIdOrderById(id).stream().map(MessageResponse::of).toList());
        data.put("escalations", escalations.findByCustomerId(id).stream().map(EscalationResponse::of).toList());
        return data;
    }

    /** GDPR erasure: personal data is removed; order rows stay, pointing at an anonymous account. */
    public void erase(Long id) {
        Customer c = get(id);
        messages.deleteByCustomerId(id);
        escalations.deleteByCustomerId(id);
        feedbacks.deleteByCustomerId(id);
        c.active = false;
        c.name = "Erased";
        c.email = "erased-" + id + "@invalid";
        c.passwordHash = "erased";
        c.personalizationConsent = false;
        c.preferredCategories.clear();
        c.preferredBrands.clear();
        c.maxBudget = null;
        audit.info("erasure customer={}", id);
    }
}
