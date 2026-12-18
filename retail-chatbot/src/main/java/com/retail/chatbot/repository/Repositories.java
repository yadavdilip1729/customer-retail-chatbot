package com.retail.chatbot.repository;

import com.retail.chatbot.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** All Spring Data repositories, grouped to keep the demo easy to browse. */
public final class Repositories {
    private Repositories() {
    }

    public interface Customers extends JpaRepository<Customer, Long> {
        Optional<Customer> findByEmail(String email);
    }

    public interface Products extends JpaRepository<Product, String> {
        @Query("""
                select p from Product p where
                (:q is null or lower(p.name) like lower(concat('%', cast(:q as string), '%'))
                  or lower(p.description) like lower(concat('%', cast(:q as string), '%'))
                  or lower(p.category) like lower(concat('%', cast(:q as string), '%')))
                and (:category is null or lower(p.category) = lower(cast(:category as string)))
                and (:brand is null or lower(p.brand) = lower(cast(:brand as string)))
                and (:minPrice is null or p.price >= :minPrice)
                and (:maxPrice is null or p.price <= :maxPrice)
                order by p.rating desc, p.price asc
                """)
        List<Product> search(@Param("q") String q, @Param("category") String category, @Param("brand") String brand,
                             @Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice);

        @Query("select distinct p.category from Product p order by p.category")
        List<String> categories();
    }

    public interface Orders extends JpaRepository<CustomerOrder, String> {
        List<CustomerOrder> findByCustomerIdOrderByOrderDateDesc(Long customerId);

        Optional<CustomerOrder> findByOrderNumberAndCustomerId(String orderNumber, Long customerId);
    }

    public interface Returns extends JpaRepository<ReturnRequest, Long> {
        Optional<ReturnRequest> findByOrderNumber(String orderNumber);

        List<ReturnRequest> findByStatus(String status);
    }

    public interface Faqs extends JpaRepository<Faq, Long> {
    }

    public interface Messages extends JpaRepository<ChatMessage, Long> {
        List<ChatMessage> findByConversationIdAndCustomerIdOrderById(String conversationId, Long customerId);

        List<ChatMessage> findByCustomerIdOrderById(Long customerId);

        void deleteByCustomerId(Long customerId);

        @Query("select count(distinct m.conversationId) from ChatMessage m")
        long countConversations();
    }

    public interface Escalations extends JpaRepository<Escalation, Long> {
        List<Escalation> findByCustomerId(Long customerId);

        void deleteByCustomerId(Long customerId);

        @Query("select count(distinct e.conversationId) from Escalation e where e.conversationId in "
                + "(select m.conversationId from ChatMessage m)")
        long countEscalatedConversations();
    }

    public interface Feedbacks extends JpaRepository<Feedback, Long> {
        long countByHelpful(boolean helpful);

        void deleteByCustomerId(Long customerId);
    }
}
