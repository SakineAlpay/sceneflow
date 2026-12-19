package com.sceneflow.service.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiServiceTest {

    private static final String MODEL = "gemini-3.5-flash-lite";

    @Test
    void apiAnahtariVarsaServisYapilandirilmisOlmali() {

        GeminiService service =
                new GeminiService("test-api-key", MODEL);

        assertTrue(service.isConfigured());
    }

    @Test
    void apiAnahtariYoksaServisYapilandirilmamisOlmali() {

        GeminiService service =
                new GeminiService("", MODEL);

        assertFalse(service.isConfigured());
    }

    @Test
    void apiAnahtariBosluklardanOlusamaz() {

        GeminiService service =
                new GeminiService("   ", MODEL);

        assertFalse(service.isConfigured());
    }

    @Test
    void modelBilgisiDogruDonmeli() {

        GeminiService service =
                new GeminiService("test-api-key", MODEL);

        assertEquals(MODEL, service.getModel());
    }

    @Test
    void apiAnahtariOlmadanIstekGonderilememeli() {

        GeminiService service =
                new GeminiService("", MODEL);

        assertThrows(IllegalStateException.class, () ->
                service.generateText("Test senaryosu üret"));
    }

    @Test
    void bosPromptReddedilmeli() {

        GeminiService service =
                new GeminiService("test-api-key", MODEL);

        assertThrows(IllegalArgumentException.class, () ->
                service.generateText("   "));
    }

    @Test
    void nullPromptReddedilmeli() {

        GeminiService service =
                new GeminiService("test-api-key", MODEL);

        assertThrows(IllegalArgumentException.class, () ->
                service.generateText(null));
    }
}