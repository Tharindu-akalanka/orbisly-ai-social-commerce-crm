package lk.crm.api.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConditionalOnProperty(name = "crm.ai.provider", havingValue = "gemini")
public class GeminiJsonClient {
    private final ObjectMapper json;
    private final String apiKey;
    private final String model;
    private final HttpClient http;

    @Autowired
    public GeminiJsonClient(
            ObjectMapper json,
            @Value("${crm.ai.gemini.api-key:}") String apiKey,
            @Value("${crm.ai.gemini.model:gemini-2.5-flash}") String model) {
        this(
                json,
                apiKey,
                model,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build());
    }

    GeminiJsonClient(ObjectMapper json, String apiKey, String model, HttpClient http) {
        if (!model.matches("[a-zA-Z0-9._-]{1,100}")) throw new IllegalArgumentException("Invalid Gemini model name");
        this.json = json;
        this.apiKey = apiKey;
        this.model = model;
        this.http = http;
    }

    public boolean ready() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String model() {
        return model;
    }

    public Result generate(String instruction, Object context, Map<String, Object> schema) {
        if (!ready()) throw unavailable();
        try {
            String input = json.writeValueAsString(context);
            if (input.length() > 60000)
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "This conversation is too long. Start a new learning conversation or shorten the message.");
            var generation = new java.util.LinkedHashMap<String, Object>();
            generation.put("responseMimeType", "application/json");
            generation.put("responseSchema", schema);
            generation.put("maxOutputTokens", 2048);
            if ("gemini-2.5-flash".equals(model)) generation.put("thinkingConfig", Map.of("thinkingBudget", 0));
            String body = json.writeValueAsString(Map.of(
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", instruction))),
                    "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", input)))),
                    "generationConfig", generation));
            HttpRequest request = HttpRequest.newBuilder(URI.create(
                            "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            // No automatic retries: a timed-out call may already have incurred usage.
            HttpResponse<java.io.InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (var stream = response.body()) {
                if (response.statusCode() != 200) throw unavailable();
                byte[] bytes = stream.readNBytes(262145);
                if (bytes.length > 262144) throw unavailable();
                JsonNode result = json.readTree(bytes);
                if (result == null || !result.isObject()) throw unavailable();
                JsonNode candidate = result.path("candidates").path(0);
                if (!"STOP".equals(candidate.path("finishReason").asText())) throw unavailable();
                StringBuilder text = new StringBuilder();
                for (JsonNode part : candidate.path("content").path("parts")) {
                    if (!part.path("thought").asBoolean() && part.path("text").isTextual())
                        text.append(part.path("text").asText());
                }
                JsonNode parsed = json.readTree(text.toString());
                if (parsed == null || !parsed.isObject()) throw unavailable();
                JsonNode usage = result.path("usageMetadata");
                long inputTokens = tokenCount(usage, "promptTokenCount");
                long totalTokens = tokenCount(usage, "totalTokenCount");
                if (totalTokens < inputTokens) throw unavailable();
                return new Result(parsed, inputTokens, totalTokens - inputTokens);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException | IllegalArgumentException exception) {
            throw unavailable();
        }
    }

    public static String text(JsonNode node, String field, int max) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank() || value.asText().length() > max) throw unavailable();
        return value.asText().trim();
    }

    private static long tokenCount(JsonNode usage, String key) {
        JsonNode value = usage.path(key);
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 0 || value.asLong() > 1000000)
            throw unavailable();
        return value.asLong();
    }

    public static ResponseStatusException unavailable() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Gemini could not complete this reply. Your saved business memories are unchanged. Try again later.");
    }

    public record Result(JsonNode value, long inputTokens, long outputTokens) {}
}
