package com.sceneflow.service.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import tools.jackson.databind.JsonNode;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GeminiService(
            @Value("${sceneflow.ai.api-key:}") String apiKey,
            @Value("${sceneflow.ai.model}") String model) {

        this.apiKey = apiKey;
        this.model = model;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(90));

        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .requestFactory(requestFactory)
                .build();
    }

    public boolean isConfigured() {

        return apiKey != null && !apiKey.isBlank();
    }

    public String getModel() {

        return model;
    }

    public String generateText(String prompt) {

        if (!isConfigured()) {

            throw new IllegalStateException(
                    "Gemini API anahtarı yapılandırılmamış.");
        }

        if (prompt == null || prompt.isBlank()) {

            throw new IllegalArgumentException(
                    "Yapay zekâ isteği boş olamaz.");
        }

        Map<String, Object> requestBody = Map.of(

                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                ),

                "generationConfig", Map.of(
                        "maxOutputTokens", 4096
                )
        );

        try {

            JsonNode response = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            return extractText(response);

        } catch (RestClientResponseException e) {

            int statusCode = e.getStatusCode().value();

            if (statusCode == 429) {

                throw new IllegalStateException(
                        "Gemini API kullanım kotası aşıldı. Daha sonra tekrar deneyiniz.");
            }

            if (statusCode == 401 || statusCode == 403) {

                throw new IllegalStateException(
                        "Gemini API bağlantı yetkisi bulunamadı.");
            }

            if (statusCode == 404) {

                throw new IllegalStateException(
                        "Seçilen Gemini modeli bulunamadı.");
            }

            throw new IllegalStateException(
                    "Gemini API isteği başarısız oldu. HTTP: "
                            + statusCode);

        } catch (RestClientException e) {

            throw new IllegalStateException(
                    "Gemini API ile bağlantı kurulamadı.");
        }
    }

    private String extractText(JsonNode response) {

        if (response == null) {

            throw new IllegalStateException(
                    "Gemini API boş yanıt döndürdü.");
        }

        JsonNode candidates = response.path("candidates");

        if (!candidates.isArray() || candidates.isEmpty()) {

            throw new IllegalStateException(
                    "Yapay zekâ yanıtı oluşturulamadı.");
        }

        JsonNode parts = candidates.get(0)
                .path("content")
                .path("parts");

        StringBuilder result = new StringBuilder();

        for (JsonNode part : parts) {

            if (!part.path("thought").asBoolean(false)
                    && part.has("text")) {

                result.append(part.path("text").asText())
                        .append("\n");
            }
        }

        if (result.toString().isBlank()) {

            throw new IllegalStateException(
                    "Gemini tarafından geçerli bir metin üretilmedi.");
        }

        return result.toString().trim();
    }
}