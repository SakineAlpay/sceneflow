package com.sceneflow.service.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiResponseTest {
    private final GeminiService service = new GeminiService("test-key", "test-model");
    private final MockRestServiceServer server;

    GeminiResponseTest() {
        var builder = RestClient.builder().baseUrl("https://example.invalid");
        server = MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(service, "restClient", builder.build());
    }

    @Test void returnsVisiblePartsInOrder() {
        server.expect(requestTo("https://example.invalid/v1beta/models/test-model:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess("""
                    {"candidates":[{"content":{"parts":[{"text":"A"},{"thought":true,"text":"hidden"},
                    {"other":1},{"text":"B"}]}}]}
                    """, MediaType.APPLICATION_JSON));
        assertEquals("A\nB", service.generateText("test"));
        server.verify();
    }

    @ParameterizedTest
    @CsvSource({"401, yetkisi", "403, yetkisi", "404, modeli", "429, kotası", "500, HTTP: 500"})
    void mapsProviderErrors(int status, String expected) {
        server.expect(method(HttpMethod.POST)).andRespond(withStatus(HttpStatus.valueOf(status)));
        var e = assertThrows(IllegalStateException.class, () -> service.generateText("test"));
        assertTrue(e.getMessage().contains(expected));
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{\"candidates\":[]}", "{\"candidates\":[{\"content\":{\"parts\":[]}}]}"})
    void rejectsEmptyResults(String json) {
        server.expect(method(HttpMethod.POST)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class, () -> service.generateText("test"));
        server.verify();
    }

    @Test void connectionFailureDoesNotExposeDetails() {
        server.expect(method(HttpMethod.POST)).andRespond(withException(new IOException("internal")));
        var error = assertThrows(IllegalStateException.class, () -> service.generateText("test"));
        assertEquals("Gemini API ile bağlantı kurulamadı.", error.getMessage());
        server.verify();
    }
}
