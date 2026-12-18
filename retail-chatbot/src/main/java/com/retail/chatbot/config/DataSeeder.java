package com.retail.chatbot.config;

import com.retail.chatbot.domain.*;
import com.retail.chatbot.repository.Repositories.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Synthetic demo data. No real people or products. */
@Component
public class DataSeeder implements CommandLineRunner {
    private final Customers customers;
    private final Products products;
    private final Orders orders;
    private final Faqs faqs;
    private final PasswordEncoder encoder;
    private final String demoPassword;

    public DataSeeder(Customers customers, Products products, Orders orders, Faqs faqs, PasswordEncoder encoder,
                      @Value("${app.demo-password}") String demoPassword) {
        this.customers = customers;
        this.products = products;
        this.orders = orders;
        this.faqs = faqs;
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        product("EL-001", "Sonix Wireless Headphones", "Electronics", "Sonix", "Over-ear Bluetooth headphones, 40h battery", 3499, 25, 4.5);
        product("EL-002", "Sonix Earbuds Lite", "Electronics", "Sonix", "True wireless earbuds with noise reduction", 1999, 60, 4.2);
        product("EL-003", "Voltix Smartwatch Active", "Electronics", "Voltix", "Fitness smartwatch with heart-rate tracking", 4499, 18, 4.3);
        product("EL-004", "Voltix Power Bank 20000", "Electronics", "Voltix", "Fast-charging 20000 mAh power bank", 1799, 80, 4.4);
        product("EL-005", "PixelPro 4K Monitor", "Electronics", "PixelPro", "27 inch 4K monitor for work and games", 24999, 7, 4.6);
        product("EL-006", "PixelPro Webcam HD", "Electronics", "PixelPro", "1080p webcam with microphone", 2299, 0, 4.0);
        product("HM-001", "HomeNest Air Fryer 4L", "Home", "HomeNest", "Oil-free cooking with digital controls", 4999, 14, 4.4);
        product("HM-002", "HomeNest Coffee Maker", "Home", "HomeNest", "Drip coffee maker, 10 cups", 2799, 22, 4.1);
        product("HM-003", "BrightCo LED Desk Lamp", "Home", "BrightCo", "Dimmable lamp with USB charging port", 1299, 45, 4.3);
        product("HM-004", "HomeNest Robot Vacuum", "Home", "HomeNest", "Self-charging robot vacuum cleaner", 15999, 9, 4.2);
        product("SP-001", "Stride Running Shoes", "Sports", "Stride", "Lightweight cushioned running shoes", 3999, 30, 4.6);
        product("SP-002", "Stride Gym Bag", "Sports", "Stride", "Water-resistant 35L gym bag", 1499, 50, 4.2);
        product("SP-003", "FlexFit Yoga Mat", "Sports", "FlexFit", "Non-slip 6mm yoga mat", 899, 70, 4.5);
        product("SP-004", "FlexFit Adjustable Dumbbells", "Sports", "FlexFit", "Pair of 2-20 kg adjustable dumbbells", 8999, 11, 4.4);
        product("FA-001", "UrbanWeave Denim Jacket", "Fashion", "UrbanWeave", "Classic-fit denim jacket", 2499, 28, 4.1);
        product("FA-002", "UrbanWeave Cotton T-Shirt", "Fashion", "UrbanWeave", "Organic cotton crew neck", 599, 120, 4.3);
        product("FA-003", "Trailblaze Backpack", "Fashion", "Trailblaze", "30L laptop backpack with rain cover", 2199, 35, 4.5);
        product("FA-004", "Trailblaze Leather Wallet", "Fashion", "Trailblaze", "Slim RFID-blocking leather wallet", 999, 90, 4.0);

        Customer priya = customer("avengers-team8@example.com", "Demo", "CUSTOMER", true);
        priya.preferredCategories.addAll(List.of("Sports", "Electronics"));
        priya.preferredBrands.add("Stride");
        priya.maxBudget = new BigDecimal("5000");
        priya = customers.save(priya);
        Customer arjun = customer("arjun@example.com", "Arjun Demo", "CUSTOMER", false);
        customer("agent@example.com", "Support Agent", "AGENT", false);

        LocalDate today = LocalDate.now();
        order("ORD-1001", priya.id, "DELIVERED", today.minusDays(12), today.minusDays(8), "TRK-84521", "SP-003", "EL-002");
        order("ORD-1002", priya.id, "SHIPPED", today.minusDays(3), today.plusDays(2), "TRK-90311", "EL-004");
        order("ORD-1003", priya.id, "DELIVERED", today.minusDays(90), today.minusDays(85), "TRK-11208", "FA-002");
        order("ORD-2001", arjun.id, "PROCESSING", today.minusDays(1), today.plusDays(5), null, "HM-002");

        faq("shipping", "How long does delivery take?", "Standard delivery takes 3 to 5 business days. Orders above Rs 999 ship free; otherwise Rs 79.");
        faq("returns", "What is the return policy?", "Delivered items can be returned within 30 days. An agent approves the request, then the refund is issued in 5 to 7 business days.");
        faq("payment", "Which payment methods are accepted?", "UPI, credit and debit cards, net banking and cash on delivery up to Rs 10,000.");
        faq("warranty", "Is there a warranty?", "Electronics carry a 1-year manufacturer warranty.");
        faq("privacy", "How is my data used?", "Your history is used for recommendations only with your consent. You can export or erase your data at any time.");
    }

    private void product(String sku, String name, String category, String brand, String description,
                         int price, int stock, double rating) {
        Product p = new Product();
        p.sku = sku;
        p.name = name;
        p.category = category;
        p.brand = brand;
        p.description = description;
        p.price = BigDecimal.valueOf(price);
        p.stock = stock;
        p.rating = rating;
        products.save(p);
    }

    private Customer customer(String email, String name, String role, boolean consent) {
        Customer c = new Customer();
        c.email = email;
        c.name = name;
        c.role = role;
        c.personalizationConsent = consent;
        c.passwordHash = encoder.encode(demoPassword);
        return customers.save(c);
    }

    private void order(String number, Long customerId, String status, LocalDate ordered, LocalDate delivery,
                       String tracking, String... skus) {
        CustomerOrder o = new CustomerOrder();
        o.orderNumber = number;
        o.customerId = customerId;
        o.status = status;
        o.orderDate = ordered;
        o.deliveryDate = delivery;
        o.trackingNumber = tracking;
        for (String sku : skus) o.items.add(products.findById(sku).orElseThrow());
        o.total = o.items.stream().map(p -> p.price).reduce(BigDecimal.ZERO, BigDecimal::add);
        orders.save(o);
    }

    private void faq(String topic, String question, String answer) {
        Faq f = new Faq();
        f.topic = topic;
        f.question = question;
        f.answer = answer;
        faqs.save(f);
    }
}
