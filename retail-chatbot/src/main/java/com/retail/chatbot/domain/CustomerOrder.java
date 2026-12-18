package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class CustomerOrder {
    @Id public String orderNumber;
    public Long customerId;
    public String status; // PROCESSING, SHIPPED, DELIVERED
    public LocalDate orderDate;
    public LocalDate deliveryDate; // expected, or actual when delivered
    public String trackingNumber;
    public BigDecimal total;

    @ManyToMany(fetch = FetchType.EAGER)
    public List<Product> items = new ArrayList<>();
}
