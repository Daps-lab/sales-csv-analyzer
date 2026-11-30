package com.ivan.analytics.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class AiSalesAnalyzer {

    private static final String DEFAULT_ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";
    private static final String DEFAULT_MODEL = "openrouter/free";

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String endpoint;
    private final String model;

    public AiSalesAnalyzer() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        this.mapper = new ObjectMapper();
        this.apiKey = System.getenv("LLM_API_KEY");
        this.endpoint = envOrDefault("LLM_ENDPOINT", DEFAULT_ENDPOINT);
        this.model = envOrDefault("LLM_MODEL", DEFAULT_MODEL);
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String analyzeSummary(String summaryText) throws Exception {
        if (!isConfigured()) {
            return "⚠️ LLM_API_KEY не задано — ШІ-коментар пропущено.";
        }

        ObjectNode body = mapper.createObjectNode();
        body.put("model", model);
        body.put("temperature", 0.3);

        ArrayNode messages = body.putArray("messages");

        ObjectNode systemMsg = messages.addObject();
        systemMsg.put("role", "system");
        systemMsg.put("content", """
                Ти бізнес-аналітик роздрібного магазину.
                Проаналізуй агрегований звіт продажів з 1С українською мовою.
                Дай короткий, практичний висновок (до 6-8 булітів):
                - головні драйвери виручки (товари та групи);
                - баланс штучних і вагових продажів;
                - на що звернути увагу власнику магазину (закупки, ціни, асортимент, можливі аномалії).
                Не вигадуй цифр, яких немає у звіті.
                """);

        ObjectNode userMsg = messages.addObject();
        userMsg.put("role", "user");
        userMsg.put("content", summaryText);

        String jsonBody = mapper.writeValueAsString(body);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(40))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Помилка ШІ API (HTTP " + response.statusCode() + "): " + response.body());
        }

        JsonNode root = mapper.readTree(response.body());
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.isNull()) {
            throw new RuntimeException("Неочікувана відповідь ШІ API: " + response.body());
        }

        return contentNode.asText().trim();
    }

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }
}