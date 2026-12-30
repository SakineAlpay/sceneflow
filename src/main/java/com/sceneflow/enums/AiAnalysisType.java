package com.sceneflow.enums;

public enum AiAnalysisType {

    JUNIT_GENERATION("JUnit Test Kodu Üret"),
    SCENARIO_GENERATION("Test Senaryosu Üret"),
    MISSING_TESTS("Eksik Testleri Belirle"),
    FAILURE_ANALYSIS("Başarısız Testleri Analiz Et"),
    REPORT("Test Analiz Raporu Oluştur");

    private final String label;

    AiAnalysisType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}