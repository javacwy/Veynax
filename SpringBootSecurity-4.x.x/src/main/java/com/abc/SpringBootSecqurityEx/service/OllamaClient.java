package com.abc.SpringBootSecqurityEx.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

@Service
public class OllamaClient {
    private final ObjectMapper mapper;
    private final boolean enabled;
    private final String baseUrl;
    private final String phrasingModel;
    private final String chatModel;
    private final String keepAlive;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    public OllamaClient(ObjectMapper mapper,
            @Value("${ai.ollama.enabled:true}") boolean enabled,
            @Value("${ai.ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${ai.ollama.phrasing-model:qwen3:4b}") String phrasingModel,
            @Value("${ai.ollama.chat-model:qwen3:4b}") String chatModel,
            @Value("${ai.ollama.keep-alive:10m}") String keepAlive) {
        this.mapper = mapper;
        this.enabled = enabled;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.phrasingModel = phrasingModel;
        this.chatModel = chatModel;
        this.keepAlive = keepAlive;
    }

    public boolean enabled() { return enabled; }
    public String phrasingModel() { return phrasingModel; }
    public String chatModel() { return chatModel; }

    public Health health() {
        if (!enabled) return new Health(false, false, false, chatModel);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/tags"))
                    .timeout(Duration.ofSeconds(2)).GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300)
                return new Health(true, false, false, chatModel);
            JsonNode models = mapper.readTree(response.body()).path("models");
            boolean available = false;
            for (JsonNode model : models) {
                String name = model.path("name").asText("");
                if (name.equalsIgnoreCase(chatModel) || name.equalsIgnoreCase(chatModel + ":latest")) {
                    available = true;
                    break;
                }
            }
            return new Health(true, true, available, chatModel);
        } catch (Exception ignored) {
            return new Health(true, false, false, chatModel);
        }
    }

    public String chat(String model, String system, String prompt, Duration timeout) {
        if (!enabled) throw new OllamaUnavailableException("Ollama is disabled");
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("model", model);
            body.put("stream", false);
            body.put("think", false);
            body.put("keep_alive", keepAlive);
            body.putObject("options").put("temperature", 0.2);
            ArrayNode messages = body.putArray("messages");
            messages.addObject().put("role", "system").put("content", system);
            messages.addObject().put("role", "user").put("content", prompt);
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat"))
                    .timeout(timeout).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300)
                throw new OllamaUnavailableException("Ollama returned HTTP " + response.statusCode());
            String content = mapper.readTree(response.body()).path("message").path("content").asText("");
            return content.replaceAll("(?is)<think>.*?</think>", "").trim();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OllamaUnavailableException("Ollama request was interrupted", ex);
        } catch (OllamaUnavailableException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new OllamaUnavailableException("Ollama request failed or timed out", ex);
        }
    }

    public record Health(boolean enabled, boolean reachable, boolean modelAvailable, String model) { }

    public static class OllamaUnavailableException extends RuntimeException {
        public OllamaUnavailableException(String message) { super(message); }
        public OllamaUnavailableException(String message, Throwable cause) { super(message, cause); }
    }
}
