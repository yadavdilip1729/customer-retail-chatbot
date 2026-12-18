package com.retail.chatbot.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.retail.chatbot.service.*;
import com.retail.chatbot.web.ApiException;
import com.retail.chatbot.web.Dtos.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * The only functions the LLM may use. The customer id comes from the login token, never from the
 * model, and there is deliberately no tool that changes orders or money.
 */
@Component
public class ChatTools {
    private final ProductService products;
    private final RecommendationService recommendations;
    private final OrderService orders;
    private final SupportService support;
    private final ObjectMapper mapper;

    public ChatTools(ProductService products, RecommendationService recommendations, OrderService orders,
                     SupportService support, ObjectMapper mapper) {
        this.products = products;
        this.recommendations = recommendations;
        this.orders = orders;
        this.support = support;
        this.mapper = mapper;
    }

    /** What happened during one chat turn, collected from real tool executions. */
    public static class Turn {
        final Long customerId;
        final String conversationId;
        final Map<String, ProductResponse> products = new LinkedHashMap<>();
        final List<String> toolsUsed = new ArrayList<>();
        boolean escalated;

        Turn(Long customerId, String conversationId) {
            this.customerId = customerId;
            this.conversationId = conversationId;
        }
    }

    public ArrayNode definitions() {
        ArrayNode tools = mapper.createArrayNode();
        String categories = String.join(", ", products.categories());
        tool(tools, "search_products", "Search the live product catalog. Prices are in INR.",
                List.of(), "query:string:Keyword such as headphones", "category:string:One of " + categories,
                "brand:string:Brand name", "min_price:number:Lowest price", "max_price:number:Highest price");
        tool(tools, "recommend_products", "Personalized recommendations for the signed-in customer.",
                List.of(), "category:string:One of " + categories, "max_price:number:Highest price");
        tool(tools, "list_my_orders", "The signed-in customer's orders with status and delivery date.", List.of());
        tool(tools, "get_order_status", "Status and tracking of one of the customer's orders.",
                List.of("order_number"), "order_number:string:For example ORD-1001");
        tool(tools, "check_return_eligibility", "Whether an order can be returned. Does not create a return.",
                List.of("order_number"), "order_number:string:For example ORD-1001");
        tool(tools, "get_faqs", "Store policies: shipping, returns, payment, warranty, privacy.", List.of());
        tool(tools, "escalate_to_agent", "Hand over to a human when the customer asks or you cannot solve it.",
                List.of("reason"), "reason:string:Short summary for the agent");
        return tools;
    }

    /** Runs one tool call and returns the JSON the model sees. Errors are returned, not hidden. */
    public String execute(String name, String argumentsJson, Turn turn) {
        try {
            JsonNode a = mapper.readTree(argumentsJson == null || argumentsJson.isBlank() ? "{}" : argumentsJson);
            Object result = switch (name) {
                case "search_products" -> remember(turn, products.search(text(a, "query"), text(a, "category"),
                        text(a, "brand"), number(a, "min_price"), number(a, "max_price"), 6));
                case "recommend_products" -> {
                    List<Recommendation> list = recommendations.recommend(turn.customerId, text(a, "category"),
                            number(a, "max_price"), 4);
                    list.forEach(r -> turn.products.put(r.product().sku(), r.product()));
                    yield list;
                }
                case "list_my_orders" -> orders.list(turn.customerId);
                case "get_order_status" -> orders.get(turn.customerId, text(a, "order_number"));
                case "check_return_eligibility" -> Map.of(
                        "result", orders.returnEligibility(turn.customerId, text(a, "order_number")),
                        "howToReturn", "The customer confirms via POST /api/orders/{orderNumber}/returns; "
                                + "a human agent then approves it.");
                case "get_faqs" -> support.faqs();
                case "escalate_to_agent" -> {
                    String reason = Objects.requireNonNullElse(text(a, "reason"), "Customer asked for help");
                    turn.escalated = true;
                    yield support.escalate(turn.customerId, turn.conversationId, PiiRedactor.redact(reason));
                }
                default -> Map.of("error", "Unknown tool " + name);
            };
            turn.toolsUsed.add(name);
            return mapper.writeValueAsString(result);
        } catch (ApiException e) {
            turn.toolsUsed.add(name);
            return error(e.getMessage());
        } catch (JsonProcessingException | NumberFormatException e) {
            return error("Invalid arguments for " + name);
        }
    }

    private String error(String message) {
        return mapper.createObjectNode().put("error", message).toString();
    }

    private List<ProductResponse> remember(Turn turn, List<ProductResponse> found) {
        found.forEach(p -> turn.products.put(p.sku(), p));
        return found;
    }

    private static String text(JsonNode a, String field) {
        String value = a.path(field).asText("");
        return value.isBlank() || "null".equals(value) ? null : value;
    }

    private static BigDecimal number(JsonNode a, String field) {
        String value = text(a, field);
        return value == null ? null : new BigDecimal(value);
    }

    /** Each param is "name:type:description". */
    private void tool(ArrayNode tools, String name, String description, List<String> required, String... params) {
        ObjectNode function = tools.addObject().put("type", "function").putObject("function");
        function.put("name", name).put("description", description);
        ObjectNode schema = function.putObject("parameters").put("type", "object");
        ObjectNode properties = schema.putObject("properties");
        for (String p : params) {
            String[] parts = p.split(":", 3);
            properties.putObject(parts[0]).put("type", parts[1]).put("description", parts[2]);
        }
        ArrayNode req = schema.putArray("required");
        required.forEach(req::add);
    }
}
