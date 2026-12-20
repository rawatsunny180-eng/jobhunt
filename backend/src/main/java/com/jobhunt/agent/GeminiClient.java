package com.jobhunt.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

// Sends one request to Gemini's generateContent endpoint and turns failures into clear messages.
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final int TRIES = 3;

    private final RestClient http;
    private final String baseUrl, apiKey, model;

    public GeminiClient(RestClient http, @Value("${app.gemini.base-url}") String baseUrl,
            @Value("${app.gemini.api-key}") String apiKey, @Value("${app.gemini.model}") String model) {
        this.http = http;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean ready() { return !apiKey.isBlank(); }
    public String model() { return model; }

    // Returns the model's reply: {"role":"model","parts":[...]}
    public JsonNode generate(ObjectNode request) {
        for (int attempt = 1; ; attempt++) {
            try {
                JsonNode body = http.post().uri(baseUrl + "/models/{m}:generateContent", model)
                        .header("x-goog-api-key", apiKey).contentType(MediaType.APPLICATION_JSON)
                        .body(request).retrieve().body(JsonNode.class);
                JsonNode content = body == null ? null : body.path("candidates").path(0).path("content");
                if (content == null || !content.path("parts").isArray()) {
                    throw new AgentException("Gemini sent an empty answer. Please try again.");
                }
                return content;
            } catch (RestClientResponseException e) {
                int code = e.getStatusCode().value();
                log.warn("Gemini returned {}: {}", code, e.getResponseBodyAsString());
                boolean busy = code == 429 || code >= 500;
                if (!busy || attempt == TRIES) throw new AgentException(explain(code));
                sleep(attempt * 15_000L); // per-minute limits clear by themselves
            } catch (RestClientException e) {
                log.warn("Gemini call failed: {}", e.getClass().getSimpleName());
                if (attempt == TRIES) throw new AgentException("Can't reach Gemini. Check your internet connection.");
                sleep(2_000);
            }
        }
    }

    private String explain(int code) {
        return switch (code) {
            case 429 -> "Gemini's free limit is used up for now. Wait a minute and try again; if it still fails, the daily limit resets tomorrow.";
            case 401, 403 -> "Gemini rejected the API key. Check GEMINI_API_KEY in .env.";
            case 404 -> "Gemini model '" + model + "' isn't available. Set another GEMINI_MODEL in .env.";
            case 400 -> "Gemini rejected the request. Check GEMINI_API_KEY in .env; the backend log has the details.";
            default -> "Gemini is having problems right now. Please try again later.";
        };
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AgentException("The search was stopped.");
        }
    }
}
