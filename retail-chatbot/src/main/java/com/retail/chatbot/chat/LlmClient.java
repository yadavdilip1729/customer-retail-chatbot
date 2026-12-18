package com.retail.chatbot.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

/** The one place the application talks to a language model. Tests replace it with a fake. */
public interface LlmClient {

    /** @param message the assistant message; may contain "tool_calls" */
    record Reply(JsonNode message, String model) {
    }

    Reply complete(ArrayNode messages, ArrayNode tools);
}
