package com.retail.chatbot.web;

import com.retail.chatbot.service.CustomerService;
import com.retail.chatbot.web.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Always "me": the customer id comes from the token, so one customer cannot read another. */
@RestController
@RequestMapping("/api/customers/me")
public class CustomerController {
    private final CustomerService customers;

    public CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @GetMapping
    public CustomerResponse me(@AuthenticationPrincipal Jwt jwt) {
        return CustomerResponse.of(customers.get(id(jwt)));
    }

    @GetMapping("/preferences")
    public Preferences preferences(@AuthenticationPrincipal Jwt jwt) {
        return Preferences.of(customers.get(id(jwt)));
    }

    @PutMapping("/preferences")
    public Preferences update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Preferences preferences) {
        return customers.updatePreferences(id(jwt), preferences);
    }

    @PutMapping("/consent")
    public CustomerResponse consent(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConsentRequest request) {
        return customers.updateConsent(id(jwt), request.personalizationConsent());
    }

    @GetMapping("/export")
    public Map<String, Object> export(@AuthenticationPrincipal Jwt jwt) {
        return customers.export(id(jwt));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void erase(@AuthenticationPrincipal Jwt jwt) {
        customers.erase(id(jwt));
    }

    static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
