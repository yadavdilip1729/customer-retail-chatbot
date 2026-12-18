package com.retail.chatbot.service;

import com.retail.chatbot.domain.CustomerOrder;
import com.retail.chatbot.domain.ReturnRequest;
import com.retail.chatbot.repository.Repositories.Orders;
import com.retail.chatbot.repository.Repositories.Returns;
import com.retail.chatbot.web.ApiException;
import com.retail.chatbot.web.Dtos.OrderResponse;
import com.retail.chatbot.web.Dtos.ReturnResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Order status and returns. In production this calls the order management API (mocked with H2). */
@Service
@Transactional
public class OrderService {
    public static final int RETURN_DAYS = 30;
    private static final Logger audit = LoggerFactory.getLogger("audit");

    private final Orders orders;
    private final Returns returns;

    public OrderService(Orders orders, Returns returns) {
        this.orders = orders;
        this.returns = returns;
    }

    public List<OrderResponse> list(Long customerId) {
        return orders.findByCustomerIdOrderByOrderDateDesc(customerId).stream().map(OrderResponse::of).toList();
    }

    public OrderResponse get(Long customerId, String orderNumber) {
        return OrderResponse.of(owned(customerId, orderNumber));
    }

    public String returnEligibility(Long customerId, String orderNumber) {
        CustomerOrder o = owned(customerId, orderNumber);
        if (returns.findByOrderNumber(o.orderNumber).isPresent()) return "A return was already requested";
        if (!"DELIVERED".equals(o.status)) return "Not eligible: order is " + o.status + ", not delivered yet";
        if (o.deliveryDate.plusDays(RETURN_DAYS).isBefore(LocalDate.now())) {
            return "Not eligible: the " + RETURN_DAYS + "-day return window has passed";
        }
        return "ELIGIBLE";
    }

    public ReturnResponse requestReturn(Long customerId, String orderNumber, String reason) {
        String eligibility = returnEligibility(customerId, orderNumber);
        if (!"ELIGIBLE".equals(eligibility)) throw new ApiException(HttpStatus.CONFLICT, eligibility);
        ReturnRequest r = new ReturnRequest();
        r.orderNumber = owned(customerId, orderNumber).orderNumber;
        r.customerId = customerId;
        r.reason = reason;
        audit.info("return requested customer={} order={}", customerId, r.orderNumber);
        return ReturnResponse.of(returns.save(r));
    }

    public List<ReturnResponse> pendingReturns() {
        return returns.findByStatus("PENDING_APPROVAL").stream().map(ReturnResponse::of).toList();
    }

    public ReturnResponse decide(Long agentId, Long returnId, boolean approve) {
        ReturnRequest r = returns.findById(returnId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Return request not found"));
        if (!"PENDING_APPROVAL".equals(r.status)) {
            throw new ApiException(HttpStatus.CONFLICT, "Return is already " + r.status);
        }
        r.status = approve ? "APPROVED" : "REJECTED";
        audit.info("return decision agent={} return={} status={}", agentId, returnId, r.status);
        return ReturnResponse.of(r);
    }

    /** Ownership check: another customer's order looks exactly like a missing one. */
    private CustomerOrder owned(Long customerId, String orderNumber) {
        return orders.findByOrderNumberAndCustomerId(
                        orderNumber == null ? "" : orderNumber.trim().toUpperCase(Locale.ROOT), customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found on your account"));
    }
}
