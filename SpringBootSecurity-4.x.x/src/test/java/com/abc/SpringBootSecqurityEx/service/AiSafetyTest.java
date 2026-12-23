package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.controller.AiExplainController;
import com.abc.SpringBootSecqurityEx.controller.AiHealthController;
import com.abc.SpringBootSecqurityEx.dtos.DashboardInsightDtos;
import com.abc.SpringBootSecqurityEx.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiSafetyTest {
    @Test
    @EnabledIfSystemProperty(named = "ai.ollama.live-test", matches = "true")
    void liveOllamaSelfTestUsesInstalledModel() {
        OllamaClient client = new OllamaClient(new ObjectMapper(), true, "http://localhost:11434",
                "qwen3:4b", "qwen3:4b", "10m");
        var health = client.health();
        assertTrue(health.reachable());
        assertTrue(health.modelAvailable());
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        AiHealthController controller = new AiHealthController(client, environment, false, 60);
        var response = controller.selfTest();
        assertFalse(response.rawAnswer().isBlank());
        System.out.println("AI_SELF_TEST_MODEL=" + response.model() + " LATENCY_MS=" + response.latencyMs());
        System.out.println("AI_SELF_TEST_RAW_ANSWER=" + response.rawAnswer());
    }

    private DashboardInsightDtos.Insight insight() {
        return new DashboardInsightDtos.Insight("TEST:2026-01-01:2026-01-01", "INFO", "Open approvals",
                List.of(new DashboardInsightDtos.Fact("Pending approvals", "12", "requests")),
                "Why are approvals waiting?", "", "TEMPLATE");
    }

    private DashboardInsightsService service(OllamaClient ollama) {
        return new DashboardInsightsService(mock(WorkOrderRepository.class), mock(ProductionPlanRepository.class),
                mock(NcrRepository.class), mock(AssetRepository.class), mock(ApprovalRequestRepository.class),
                mock(DowntimeEntryRepository.class), ollama, 20, 60);
    }

    @Test void discardsAnInventedNumberAndUsesTemplate() {
        OllamaClient ollama = mock(OllamaClient.class);
        when(ollama.enabled()).thenReturn(true);
        when(ollama.chatModel()).thenReturn("qwen3:4b");
        when(ollama.chat(anyString(), anyString(), anyString(), any())).thenReturn("There are 17 pending approvals.");
        var result = service(ollama).explain(insight(), "Why?");
        assertEquals("TEMPLATE", result.answeredBy());
        assertTrue(result.answer().contains("12"));
    }

    @Test void fallsBackWhenOllamaTimesOut() {
        OllamaClient ollama = mock(OllamaClient.class);
        when(ollama.enabled()).thenReturn(true);
        when(ollama.chatModel()).thenReturn("qwen3:4b");
        when(ollama.chat(anyString(), anyString(), anyString(), any())).thenThrow(new OllamaClient.OllamaUnavailableException("timed out"));
        assertEquals("TEMPLATE", service(ollama).explain(insight(), "Why?").answeredBy());
    }

    @Test void rateLimitsEachAuthenticatedUserAtTwentyPerMinute() {
        DashboardInsightsService insights = mock(DashboardInsightsService.class);
        when(insights.recompute("id")).thenReturn(insight());
        when(insights.explain(any(), any())).thenReturn(new DashboardInsightDtos.Explanation("No more detail.", insight().facts(), "TEMPLATE", Instant.now()));
        AiExplainController controller = new AiExplainController(insights, mock(AuditEventRepository.class), true);
        var auth = UsernamePasswordAuthenticationToken.authenticated("viewer", "n/a", List.of(new SimpleGrantedAuthority("ROLE_VIEWER")));
        for (int i = 0; i < 20; i++) controller.explain(new DashboardInsightDtos.ExplainRequest("id", "Why?"), auth);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.explain(new DashboardInsightDtos.ExplainRequest("id", "Why?"), auth));
        assertEquals(429, error.getStatusCode().value());
    }

    @Test void chatStripsThinkBlocksAndSendsSafeOptions() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        StringBuilder requestBody = new StringBuilder();
        server.createContext("/api/chat", exchange -> {
            requestBody.append(new String(exchange.getRequestBody().readAllBytes()));
            byte[] response = "{\"message\":{\"content\":\"<think>private reasoning</think> 3, 7, and 11.\"}}".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            OllamaClient client = new OllamaClient(new ObjectMapper(), true,
                    "http://localhost:" + server.getAddress().getPort(), "qwen3:4b", "qwen3:4b", "10m");
            assertEquals("3, 7, and 11.", client.chat("qwen3:4b", "system", "test", java.time.Duration.ofSeconds(2)));
            assertTrue(requestBody.toString().contains("\"stream\":false"));
            assertTrue(requestBody.toString().contains("\"think\":false"));
            assertTrue(requestBody.toString().contains("\"temperature\":0.2"));
        } finally {
            server.stop(0);
        }
    }
}
