package com.retail.chatbot.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.retail.chatbot.config.LlmProperties;
import com.retail.chatbot.web.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;

/** Calls POST {base-url}/chat/completions (OpenAI or any OpenAI-compatible gateway). */
@Component
public class OpenAiClient implements LlmClient {
    private static final Logger log = LoggerFactory.getLogger(OpenAiClient.class);

    private final LlmProperties props;
    private final ObjectMapper mapper;
    private final RestClient http;

    public OpenAiClient(LlmProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build());
        factory.setReadTimeout(Duration.ofSeconds(props.timeoutSeconds()));
        this.http = RestClient.builder().baseUrl(props.baseUrl()).requestFactory(factory).build();
    }

    @Override
    public Reply complete(ArrayNode messages, ArrayNode tools) {
        if (props.apiKey() == null || props.apiKey().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI is not configured: set the OPENAI_API_KEY environment variable");
        }
        // Primary model, then at most one fallback model.
        var models = new LinkedHashSet<>(List.of(props.model()));
        if (props.fallbackModel() != null && !props.fallbackModel().isBlank()) models.add(props.fallbackModel());
        for (String model : models) {
            try {
                return call(model, messages, tools);
            } catch (RestClientResponseException e) {
                log.error("LLM call failed model={} status={}", model, e.getStatusCode().value());
            } catch (RestClientException e) {
                log.error("LLM call failed model={} error={}", model, e.getMostSpecificCause().toString());
            }
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "The AI assistant is unavailable right now. Please try again or ask for a live agent.");
    }

    private Reply call(String model, ArrayNode messages, ArrayNode tools) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", model);
        body.set("messages", messages);
        body.set("tools", tools);

        long start = System.currentTimeMillis();
        JsonNode response = http.post().uri("/chat/completions")
                .header("Authorization", "Bearer " + props.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body.toString().getBytes(StandardCharsets.UTF_8)) // sends Content-Length
                .retrieve()
                .body(JsonNode.class);
        JsonNode message = response == null ? null : response.path("choices").path(0).path("message");
        if (message == null || message.isMissingNode()) {
            throw new RestClientException("Response had no choices");
        }
        log.info("LLM model={} latencyMs={} tokens={}", model, System.currentTimeMillis() - start,
                response.path("usage").path("total_tokens").asInt());
        return new Reply(message, model);
    }
}
