package com.retail.chatbot.service;

import com.retail.chatbot.domain.Customer;
import com.retail.chatbot.domain.Product;
import com.retail.chatbot.repository.Repositories.Orders;
import com.retail.chatbot.repository.Repositories.Products;
import com.retail.chatbot.web.Dtos.ProductResponse;
import com.retail.chatbot.web.Dtos.Recommendation;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Explainable scoring over preferences and purchase history. The LLM phrases the result,
 * it does not invent products. Without consent only popular items are returned.
 */
@Service
public class RecommendationService {
    private final Products products;
    private final Orders orders;
    private final CustomerService customers;

    public RecommendationService(Products products, Orders orders, CustomerService customers) {
        this.products = products;
        this.orders = orders;
        this.customers = customers;
    }

    private record Scored(Product product, double score, String reason) {
    }

    public List<Recommendation> recommend(Long customerId, String category, BigDecimal maxPrice, int limit) {
        Customer c = customers.get(customerId);
        boolean personal = c.personalizationConsent;
        List<Product> bought = personal
                ? orders.findByCustomerIdOrderByOrderDateDesc(customerId).stream().flatMap(o -> o.items.stream()).toList()
                : List.of();
        Set<String> boughtSkus = bought.stream().map(p -> p.sku).collect(Collectors.toSet());
        Set<String> boughtCategories = bought.stream().map(p -> p.category).collect(Collectors.toSet());
        BigDecimal cap = maxPrice != null ? maxPrice : (personal ? c.maxBudget : null);
        String wanted = category == null || category.isBlank() ? null : category.trim();

        return products.search(null, wanted, null, null, cap).stream()
                .filter(p -> p.stock > 0 && !boughtSkus.contains(p.sku))
                .map(p -> score(p, c, personal, boughtCategories))
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(Math.max(1, Math.min(limit, 10)))
                .map(s -> new Recommendation(ProductResponse.of(s.product()), s.reason()))
                .toList();
    }

    private Scored score(Product p, Customer c, boolean personal, Set<String> boughtCategories) {
        double score = p.rating;
        List<String> reasons = new ArrayList<>();
        if (personal) {
            if (c.preferredCategories.contains(p.category)) {
                score += 3;
                reasons.add("you like " + p.category);
            }
            if (c.preferredBrands.contains(p.brand)) {
                score += 2;
                reasons.add("from " + p.brand + ", a brand you prefer");
            }
            if (boughtCategories.contains(p.category)) {
                score += 1.5;
                reasons.add("goes with your earlier " + p.category + " purchase");
            }
        }
        if (reasons.isEmpty()) reasons.add("highly rated (" + p.rating + ")");
        return new Scored(p, score, String.join("; ", reasons));
    }
}
