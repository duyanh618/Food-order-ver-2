package com.foodplatform.ai.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class OpenAiDtos {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmbeddingRequest {
        public String model;
        public String input;
        public Integer dimensions;

        public EmbeddingRequest() {}

        public EmbeddingRequest(String model, String input, Integer dimensions) {
            this.model = model;
            this.input = input;
            this.dimensions = dimensions;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EmbeddingResponse {
        public List<EmbeddingData> data;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EmbeddingData {
        public int index;
        public List<Double> embedding;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChatCompletionRequest {
        public String model;
        public List<Message> messages;
        public Double temperature;

        @JsonProperty("max_tokens")
        public Integer maxTokens;

        public ChatCompletionRequest() {}

        public ChatCompletionRequest(String model, List<Message> messages, Double temperature, Integer maxTokens) {
            this.model = model;
            this.messages = messages;
            this.temperature = temperature;
            this.maxTokens = maxTokens;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Message {
        public String role;
        public String content;

        public Message() {}

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ChatCompletionResponse {
        public List<Choice> choices;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Choice {
        public int index;
        public Message message;
    }
}
