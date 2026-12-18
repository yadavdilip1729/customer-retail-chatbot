package com.retail.chatbot.web;

import com.retail.chatbot.domain.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Request and response bodies. Entities are never returned directly, so password hashes cannot leak. */
public final class Dtos {
    private Dtos() {
    }

    public record RegisterRequest(@NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 64) String password,
                                  @NotBlank @Size(max = 80) String name,
                                  boolean personalizationConsent) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record TokenResponse(String token, String tokenType, long expiresInSeconds, String name, String role) {
    }

    public record CustomerResponse(Long id, String name, String email, boolean personalizationConsent,
                                   Instant consentUpdatedAt) {
        public static CustomerResponse of(Customer c) {
            return new CustomerResponse(c.id, c.name, c.email, c.personalizationConsent, c.consentUpdatedAt);
        }
    }

    public record Preferences(@Size(max = 10) Set<@NotBlank @Size(max = 40) String> preferredCategories,
                              @Size(max = 10) Set<@NotBlank @Size(max = 40) String> preferredBrands,
                              @Positive BigDecimal maxBudget) {
        public static Preferences of(Customer c) {
            return new Preferences(c.preferredCategories, c.preferredBrands, c.maxBudget);
        }
    }

    public record ConsentRequest(@NotNull Boolean personalizationConsent) {
    }

    public record ProductResponse(String sku, String name, String category, String brand, String description,
                                  BigDecimal price, String currency, int stock, boolean inStock, double rating) {
        public static ProductResponse of(Product p) {
            return new ProductResponse(p.sku, p.name, p.category, p.brand, p.description, p.price, "INR",
                    p.stock, p.stock > 0, p.rating);
        }
    }

    public record Recommendation(ProductResponse product, String reason) {
    }

    public record OrderResponse(String orderNumber, String status, LocalDate orderDate, LocalDate deliveryDate,
                                String trackingNumber, BigDecimal total, List<String> items) {
        public static OrderResponse of(CustomerOrder o) {
            return new OrderResponse(o.orderNumber, o.status, o.orderDate, o.deliveryDate, o.trackingNumber,
                    o.total, o.items.stream().map(p -> p.name).toList());
        }
    }

    public record ReturnCreate(@NotBlank @Size(max = 250) String reason) {
    }

    public record ReturnDecision(@NotNull Boolean approve) {
    }

    public record ReturnResponse(Long id, String orderNumber, String reason, String status) {
        public static ReturnResponse of(ReturnRequest r) {
            return new ReturnResponse(r.id, r.orderNumber, r.reason, r.status);
        }
    }

    public record FaqResponse(String topic, String question, String answer) {
        public static FaqResponse of(Faq f) {
            return new FaqResponse(f.topic, f.question, f.answer);
        }
    }

    public record ChatRequest(@NotBlank @Size(max = 1000) String message, @Size(max = 64) String conversationId) {
    }

    public record ChatResponse(String conversationId, String reply, String intent,
                               List<ProductResponse> products, List<String> toolsUsed,
                               boolean escalated, String model) {
    }

    public record MessageResponse(String role, String content, String intent, Instant createdAt) {
        public static MessageResponse of(ChatMessage m) {
            return new MessageResponse(m.role, m.content, m.intent, m.createdAt);
        }
    }

    public record EscalationRequest(@NotBlank @Size(max = 500) String reason, @Size(max = 64) String conversationId) {
    }

    public record EscalationResponse(Long id, String conversationId, String reason, String status, Instant createdAt) {
        public static EscalationResponse of(Escalation e) {
            return new EscalationResponse(e.id, e.conversationId, e.reason, e.status, e.createdAt);
        }
    }

    public record FeedbackRequest(@NotBlank @Size(max = 64) String conversationId, @NotNull Boolean helpful,
                                  @Size(max = 500) String comment) {
    }

    public record Metrics(long conversations, long escalatedConversations, double resolutionRatePercent,
                          long helpfulVotes, long unhelpfulVotes) {
    }
}
