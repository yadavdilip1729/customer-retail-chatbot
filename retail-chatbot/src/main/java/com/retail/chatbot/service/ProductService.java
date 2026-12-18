package com.retail.chatbot.service;

import com.retail.chatbot.repository.Repositories.Products;
import com.retail.chatbot.web.ApiException;
import com.retail.chatbot.web.Dtos.ProductResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** Product catalog lookup. In production this calls the e-commerce platform API. */
@Service
public class ProductService {
    private final Products products;

    public ProductService(Products products) {
        this.products = products;
    }

    public List<ProductResponse> search(String q, String category, String brand, BigDecimal minPrice,
                                        BigDecimal maxPrice, int limit) {
        return products.search(blankToNull(q), blankToNull(category), blankToNull(brand), minPrice, maxPrice)
                .stream().limit(Math.max(1, Math.min(limit, 20))).map(ProductResponse::of).toList();
    }

    public ProductResponse get(String sku) {
        return products.findById(sku).map(ProductResponse::of)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    public List<String> categories() {
        return products.categories();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
