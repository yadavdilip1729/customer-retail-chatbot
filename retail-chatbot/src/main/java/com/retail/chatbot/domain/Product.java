package com.retail.chatbot.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Product {
    @Id public String sku;
    public String name;
    public String category;
    public String brand;
    @Column(length = 1000) public String description;
    public BigDecimal price;
    public int stock;
    public double rating;
}
