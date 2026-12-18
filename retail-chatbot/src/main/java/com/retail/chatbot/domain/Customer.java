package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/** Customer profile, preferences and consent. Public fields keep the demo entities short. */
@Entity
public class Customer {
    @Id @GeneratedValue public Long id;
    @Column(unique = true, nullable = false) public String email;
    @Column(nullable = false) public String passwordHash;
    public String name;
    public String role = "CUSTOMER";
    public boolean active = true;
    public boolean personalizationConsent;
    public Instant consentUpdatedAt;

    @ElementCollection(fetch = FetchType.EAGER) public Set<String> preferredCategories = new LinkedHashSet<>();
    @ElementCollection(fetch = FetchType.EAGER) public Set<String> preferredBrands = new LinkedHashSet<>();
    public BigDecimal maxBudget;
}
