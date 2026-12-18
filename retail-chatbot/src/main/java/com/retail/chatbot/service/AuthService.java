package com.retail.chatbot.service;

import com.retail.chatbot.domain.Customer;
import com.retail.chatbot.repository.Repositories.Customers;
import com.retail.chatbot.web.ApiException;
import com.retail.chatbot.web.Dtos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {
    private static final int MAX_FAILURES = 5;
    private static final long LOCK_SECONDS = 300;

    private final Customers customers;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwt;
    private final long tokenMinutes;
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    private record Failures(int count, Instant last) {
    }

    public AuthService(Customers customers, PasswordEncoder encoder, JwtEncoder jwt,
                       @Value("${app.token-minutes}") long tokenMinutes) {
        this.customers = customers;
        this.encoder = encoder;
        this.jwt = jwt;
        this.tokenMinutes = tokenMinutes;
    }

    public TokenResponse register(RegisterRequest r) {
        String email = r.email().toLowerCase(Locale.ROOT);
        if (customers.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        Customer c = new Customer();
        c.email = email;
        c.passwordHash = encoder.encode(r.password());
        c.name = r.name();
        c.personalizationConsent = r.personalizationConsent();
        c.consentUpdatedAt = Instant.now();
        return token(customers.save(c));
    }

    public TokenResponse login(LoginRequest r) {
        String email = r.email().toLowerCase(Locale.ROOT);
        Failures f = failures.get(email);
        if (f != null && f.count() >= MAX_FAILURES && f.last().plusSeconds(LOCK_SECONDS).isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many failed logins. Try again later");
        }
        Customer c = customers.findByEmail(email)
                .filter(x -> x.active && encoder.matches(r.password(), x.passwordHash))
                .orElse(null);
        if (c == null) {
            failures.merge(email, new Failures(1, Instant.now()),
                    (old, one) -> new Failures(old.count() + 1, one.last()));
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        failures.remove(email);
        return token(c);
    }

    private TokenResponse token(Customer c) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .subject(String.valueOf(c.id))
                .claim("role", c.role)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(tokenMinutes * 60))
                .build();
        String value = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(value, "Bearer", tokenMinutes * 60, c.name, c.role);
    }
}
