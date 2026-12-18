package com.retail.chatbot.web;

import com.retail.chatbot.service.ProductService;
import com.retail.chatbot.service.RecommendationService;
import com.retail.chatbot.service.SupportService;
import com.retail.chatbot.web.Dtos.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final ProductService products;
    private final RecommendationService recommendations;
    private final SupportService support;

    public CatalogController(ProductService products, RecommendationService recommendations,
                             SupportService support) {
        this.products = products;
        this.recommendations = recommendations;
        this.support = support;
    }

    @GetMapping("/products")
    public List<ProductResponse> search(@RequestParam(name = "q", required = false) String q,
                                        @RequestParam(name = "category", required = false) String category,
                                        @RequestParam(name = "brand", required = false) String brand,
                                        @RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
                                        @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
                                        @RequestParam(name = "limit", defaultValue = "10") int limit) {
        return products.search(q, category, brand, minPrice, maxPrice, limit);
    }

    @GetMapping("/products/{sku}")
    public ProductResponse product(@PathVariable("sku") String sku) {
        return products.get(sku);
    }

    @GetMapping("/recommendations")
    public List<Recommendation> recommend(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(name = "category", required = false) String category,
                                          @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
                                          @RequestParam(name = "limit", defaultValue = "4") int limit) {
        return recommendations.recommend(CustomerController.id(jwt), category, maxPrice, limit);
    }

    @GetMapping("/faqs")
    public List<FaqResponse> faqs() {
        return support.faqs();
    }
}
