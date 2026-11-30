package com.ivan.analytics.telegram;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class TelegramNotifier {

    private static final int MAX_MESSAGE_LENGTH = 4096;

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final String botToken;
    private final String chatId;

    public TelegramNotifier() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        this.mapper = new ObjectMapper();
        // ✅ Читаем переменные окружения по их ИМЕНАМ, а не по значениям
        this.botToken = System.getenv("TG_BOT_TOKEN");
        this.chatId = System.getenv("TG_CHAT_ID");
    }

    public boolean isConfigured() {
        return botToken != null && !botToken.isBlank()
                && chatId != null && !chatId.isBlank();
    }



    public void sendMessage(String text) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("TG_BOT_TOKEN або TG_CHAT_ID не задано.");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Неможливо надіслати порожнє повідомлення в Telegram.");
        }

        String url = "https://api.telegram.org/bot" + botToken + "/sendMessage";
        for (String chunk : splitText(text, MAX_MESSAGE_LENGTH)) {
            ObjectNode payload = mapper.createObjectNode();
            payload.put("chat_id", chatId);
            payload.put("text", chunk);
            payload.put("disable_web_page_preview", true);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("Помилка Telegram API (HTTP " + response.statusCode() + "): " + response.body());
            }

            if (!mapper.readTree(response.body()).path("ok").asBoolean(false)) {
                throw new RuntimeException("Telegram API відхилив повідомлення: " + response.body());
            }
        }
    }

    private List<String> splitText(String text, int maxLen) {
        List<String> parts = new ArrayList<>();
        if (text.length() <= maxLen) {
            parts.add(text);
            return parts;
        }

        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + maxLen, text.length());
            if (end < text.length()
                    && Character.isHighSurrogate(text.charAt(end - 1))
                    && Character.isLowSurrogate(text.charAt(end))) {
                end--;
            }
            if (end < text.length()) {
                int lastNewline = text.lastIndexOf('\n', end);
                if (lastNewline > start) {
                    end = lastNewline;
                }
            }
            parts.add(text.substring(start, end));
            start = (end < text.length() && text.charAt(end) == '\n') ? end + 1 : end;
        }
        return parts;
    }
}
