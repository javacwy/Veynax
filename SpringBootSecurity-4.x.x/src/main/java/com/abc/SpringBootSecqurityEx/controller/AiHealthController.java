package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.service.OllamaClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/ai")
@PreAuthorize("isAuthenticated()")
public class AiHealthController {
    private final OllamaClient ollama;
    private final Environment environment;
    private final boolean selfTestEnabled;
    private final int chatTimeoutSeconds;

    public AiHealthController(OllamaClient ollama, Environment environment,
            @Value("${ai.self-test.enabled:false}") boolean selfTestEnabled,
            @Value("${ai.ollama.chat-timeout-seconds:60}") int chatTimeoutSeconds) {
        this.ollama = ollama;
        this.environment = environment;
        this.selfTestEnabled = selfTestEnabled;
        this.chatTimeoutSeconds = chatTimeoutSeconds;
    }

    @GetMapping("/health")
    public OllamaClient.Health health() {
        return ollama.health();
    }

    @GetMapping("/self-test")
    public SelfTest selfTest() {
        if (!selfTestEnabled && !environment.acceptsProfiles(Profiles.of("dev")))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "AI self-test is disabled");
        Instant start = Instant.now();
        String answer = ollama.chat(ollama.chatModel(),
                "This is a harmless connectivity check. Do not treat the figures as factory data.",
                "Restate the sample numbers 3, 7, and 11 in one short sentence.",
                Duration.ofSeconds(Math.max(1, chatTimeoutSeconds)));
        return new SelfTest(ollama.chatModel(), answer, Duration.between(start, Instant.now()).toMillis(), Instant.now());
    }

    public record SelfTest(String model, String rawAnswer, long latencyMs, Instant generatedAt) { }
}
