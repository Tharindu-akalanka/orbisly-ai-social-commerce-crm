package lk.crm.api.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

class GeminiJsonClientTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void parsesStructuredReplyAndUsageAndSendsKeyOnlyInHeader() throws Exception {
        HttpClient http = mock(HttpClient.class);
        respond(http, 200, envelope("STOP", "{\"message\":\"Hello\",\"facts\":[]}"));
        var client = new GeminiJsonClient(json, "test-server-key", "gemini-2.5-flash", http);
        var result = client.generate("Interview the owner", Map.of("message", "We sell stationery"), schema());
        assertEquals("Hello", result.value().path("message").asText());
        assertEquals(12, result.inputTokens());
        assertEquals(8, result.outputTokens());
        var capture = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(capture.capture(), any(HttpResponse.BodyHandler.class));
        var request = capture.getValue();
        assertEquals(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
                request.uri().toString());
        assertNull(request.uri().getQuery());
        assertEquals(
                "test-server-key",
                request.headers().firstValue("x-goog-api-key").orElseThrow());
        assertTrue(request.timeout().orElseThrow().toSeconds() <= 25);
    }

    @Test
    void providerFailuresAreSafeAndAreNotRetried() throws Exception {
        HttpClient http = mock(HttpClient.class);
        respond(http, 429, "provider-secret-error-body");
        var client = new GeminiJsonClient(json, "test-server-key", "gemini-2.5-flash", http);
        var error = assertThrows(ResponseStatusException.class, () -> client.generate("test", Map.of(), schema()));
        assertEquals(503, error.getStatusCode().value());
        assertFalse(error.getReason().contains("secret"));
        verify(http, times(1)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    void blockedTruncatedAndMalformedResponsesAreRejected() throws Exception {
        for (String body : List.of(
                envelope("MAX_TOKENS", "{}"),
                envelope("SAFETY", "{}"),
                envelope("STOP", "not json"),
                "{\"candidates\":[]}",
                "null")) {
            HttpClient http = mock(HttpClient.class);
            respond(http, 200, body);
            var client = new GeminiJsonClient(json, "test-key", "gemini-2.5-flash", http);
            assertThrows(ResponseStatusException.class, () -> client.generate("test", Map.of(), schema()));
        }
    }

    @Test
    void missingKeyNeverSendsRequest() {
        HttpClient http = mock(HttpClient.class);
        var client = new GeminiJsonClient(json, "", "gemini-2.5-flash", http);
        assertFalse(client.ready());
        assertThrows(ResponseStatusException.class, () -> client.generate("test", Map.of(), schema()));
        verifyNoInteractions(http);
    }

    @Test
    void rejectsModelPathInjection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new GeminiJsonClient(json, "test-key", "../bad?key=x", mock(HttpClient.class)));
    }

    private static Map<String, Object> schema() {
        return Map.of("type", "OBJECT");
    }

    private String envelope(String finish, String text) throws Exception {
        return json.writeValueAsString(Map.of(
                "candidates",
                List.of(Map.of("finishReason", finish, "content", Map.of("parts", List.of(Map.of("text", text))))),
                "usageMetadata",
                Map.of("promptTokenCount", 12, "totalTokenCount", 20)));
    }

    @SuppressWarnings("unchecked")
    private static void respond(HttpClient http, int status, String body) throws Exception {
        HttpResponse<InputStream> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);
    }
}
