package com.retail.chatbot;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.retail.chatbot.chat.LlmClient;
import com.retail.chatbot.chat.PiiRedactor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs the real app and database; only the LLM is faked. */
@SpringBootTest
@AutoConfigureMockMvc
class ChatbotApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockitoBean LlmClient llm;

    @Test
    void protectedApisNeedLogin() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"hi\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void catalogFiltersByPrice() throws Exception {
        mvc.perform(get("/api/products").param("maxPrice", "5000").param("category", "Electronics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.price > 5000)]").isEmpty())
                .andExpect(jsonPath("$[0].sku").exists());
    }

    @Test
    void customerSeesOnlyOwnOrders() throws Exception {
        String arjun = token("arjun@example.com");
        mvc.perform(get("/api/orders/ORD-1001").header("Authorization", arjun)).andExpect(status().isNotFound());
        mvc.perform(get("/api/agent/metrics").header("Authorization", arjun)).andExpect(status().isForbidden());
    }

    @Test
    void chatRunsTheToolAndReturnsRealProducts() throws Exception {
        ObjectNode toolCall = mapper.createObjectNode().put("role", "assistant").putNull("content");
        ObjectNode call = toolCall.putArray("tool_calls").addObject().put("id", "c1").put("type", "function");
        call.putObject("function").put("name", "search_products").put("arguments", "{\"max_price\":5000}");
        ObjectNode answer = mapper.createObjectNode().put("role", "assistant").put("content", "Here are some options.");
        when(llm.complete(any(ArrayNode.class), any(ArrayNode.class)))
                .thenReturn(new LlmClient.Reply(toolCall, "fake"), new LlmClient.Reply(answer, "fake"));

        mvc.perform(post("/api/chat").header("Authorization", token("avengers-team8@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"I need product info less than 5,000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent").value("PRODUCT_SEARCH"))
                .andExpect(jsonPath("$.products[0].sku").exists())
                .andExpect(jsonPath("$.products[?(@.price > 5000)]").isEmpty());
    }

    @Test
    void returnsNeedAnEligibleOrder() throws Exception {
        String priya = token("avengers-team8@example.com");
        mvc.perform(post("/api/orders/ORD-1003/returns").header("Authorization", priya)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"too small\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/orders/ORD-1001/returns").header("Authorization", priya)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"damaged\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));
    }

    @Test
    void personalDataIsRedacted() {
        String out = PiiRedactor.redact("card 4111 1111 1111 1111, mail a@b.com, phone 9876543210");
        assertFalse(out.contains("4111"));
        assertFalse(out.contains("a@b.com"));
        assertFalse(out.contains("9876543210"));
    }

    private String token(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Demo@12345\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).get("token").asText();
    }
}
