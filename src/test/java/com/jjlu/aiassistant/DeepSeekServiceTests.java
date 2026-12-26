package com.jjlu.aiassistant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jjlu.aiassistant.exception.BusinessException;
import com.jjlu.aiassistant.service.Impl.DeepSeekServiceImpl;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class DeepSeekServiceTests {
    private HttpServer server;
    private volatile String request;
    private volatile String auth;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private DeepSeekServiceImpl client(String key, Duration timeout) {
        return new DeepSeekServiceImpl(WebClient.create(), key,
                "http://127.0.0.1:" + server.getAddress().getPort(), "test-model", timeout);
    }

    private void respond(int code, String json) {
        server.createContext("/chat/completions", exchange -> {
            try (exchange) {
                auth = exchange.getRequestHeaders().getFirst("Authorization");
                request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(code, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
    }

    @Test
    void sendsUserMessageAndReadsFirstChoice() throws Exception {
        respond(200, """
                {"choices":[{"message":{"role":"assistant","content":"你好"}}],"usage":{}}
                """);
        assertEquals("你好", client("dummy", Duration.ofSeconds(5)).chat("测试"));
        assertEquals("Bearer dummy", auth);
        var mapper = new ObjectMapper();
        assertEquals(mapper.readTree("""
                {"model":"test-model","stream":false,"messages":[{"role":"user","content":"测试"}]}
                """), mapper.readTree(request));
    }

    @ParameterizedTest
    @CsvSource({"401,502", "402,503", "429,429", "503,503", "200,502"})
    void handlesUpstreamFailures(int upstream, int expected) {
        respond(upstream, "{\"choices\":[],\"detail\":\"private\"}");
        var error = assertThrows(BusinessException.class,
                () -> client("dummy", Duration.ofSeconds(5)).chat("hello"));
        assertEquals(expected, error.getStatus().value());
        assertFalse(error.getMessage().contains("private"));
    }

    @Test
    void missingKey() {
        var error = assertThrows(BusinessException.class,
                () -> client("", Duration.ofSeconds(1)).chat("hello"));
        assertEquals(503, error.getStatus().value());
    }

    @Test
    void limitsWaitTime() {
        server.createContext("/chat/completions", exchange -> {});
        var error = assertThrows(BusinessException.class,
                () -> client("dummy", Duration.ofMillis(150)).chat("hello"));
        assertEquals(504, error.getStatus().value());
    }
}
