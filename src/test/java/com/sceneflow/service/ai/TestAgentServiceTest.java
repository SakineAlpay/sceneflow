package com.sceneflow.service.ai;

import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.enums.AiAnalysisType;
import com.sceneflow.enums.AiTestModule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TestAgentServiceTest {

    @Mock
    private GeminiService geminiService;

    @Mock
    private TestReportService testReportService;

    @InjectMocks
    private TestAgentService testAgentService;

    @Test
    void modulSecilmedigindeHataVermeli() {

        assertThrows(IllegalArgumentException.class, () ->
                testAgentService.analyze(
                        null,
                        AiAnalysisType.REPORT
                ));

        verifyNoInteractions(geminiService, testReportService);
    }

    @Test
    void analizTuruSecilmedigindeHataVermeli() {

        assertThrows(IllegalArgumentException.class, () ->
                testAgentService.analyze(
                        AiTestModule.BUDGET,
                        null
                ));

        verifyNoInteractions(geminiService, testReportService);
    }

    @Test
    void eksikTestAnalizindeBelirliModulSecilmeli() {

        assertThrows(IllegalArgumentException.class, () ->
                testAgentService.analyze(
                        AiTestModule.ALL,
                        AiAnalysisType.MISSING_TESTS
                ));

        verifyNoInteractions(geminiService);
    }

    @Test
    void senaryoUretimindeBelirliModulSecilmeli() {

        assertThrows(IllegalArgumentException.class, () ->
                testAgentService.analyze(
                        AiTestModule.ALL,
                        AiAnalysisType.SCENARIO_GENERATION
                ));

        verifyNoInteractions(geminiService);
    }

    @Test
    void raporYoksaGeminiyeIstekGonderilmemeli() {

        when(testReportService.readReports(AiTestModule.ALL))
                .thenReturn(new TestReportSummary(
                        0, 0, 0, 0, 0, 0, 0,
                        List.of()
                ));

        String result = testAgentService.analyze(
                AiTestModule.ALL,
                AiAnalysisType.FAILURE_ANALYSIS
        );

        assertTrue(result.contains("Maven"));

        verifyNoInteractions(geminiService);
    }

    @Test
    void basarisizTestYoksaGeminiyeIstekGonderilmemeli() {

        basariliButceRaporuHazirla();

        String result = testAgentService.analyze(
                AiTestModule.BUDGET,
                AiAnalysisType.FAILURE_ANALYSIS
        );

        assertTrue(result.contains("bulunmamaktadır"));

        verifyNoInteractions(geminiService);
    }

    @Test
    void testSenaryosuUretilebilmeli() {

        basariliButceRaporuHazirla();

        when(geminiService.generateText(anyString()))
                .thenReturn("Yeni test senaryosu");

        String result = testAgentService.analyze(
                AiTestModule.BUDGET,
                AiAnalysisType.SCENARIO_GENERATION
        );

        assertEquals("Yeni test senaryosu", result);

        verify(geminiService).generateText(anyString());
    }

    @Test
    void eksikTestAnalizindeMevcutTestlerGeminiyeGonderilmeli() {

        basariliButceRaporuHazirla();

        when(geminiService.generateText(anyString()))
                .thenReturn("Eksik test önerisi");

        String result = testAgentService.analyze(
                AiTestModule.BUDGET,
                AiAnalysisType.MISSING_TESTS
        );

        ArgumentCaptor<String> captor =
                ArgumentCaptor.forClass(String.class);

        verify(geminiService).generateText(captor.capture());

        String prompt = captor.getValue();

        assertEquals("Eksik test önerisi", result);
        assertTrue(prompt.contains("ExpenseServiceTest"));
        assertTrue(prompt.contains("harcamaOlusturulmali"));
        assertTrue(prompt.contains("PASSED"));
        assertTrue(prompt.contains("Toplam test: 1"));
    }

    @Test
    void basarisizTestlerAnalizEdilebilmeli() {

        TestReportSummary summary = new TestReportSummary(
                1, 0, 1, 0, 0, 1, 0,
                List.of(
                        new TestReportSummary.TestCaseResult(
                                "ExpenseServiceTest",
                                "butceHesaplanmali",
                                "FAILED",
                                "AssertionError"
                        )
                )
        );

        when(testReportService.readReports(AiTestModule.BUDGET))
                .thenReturn(summary);

        when(geminiService.generateText(anyString()))
                .thenReturn("Bütçe hesaplama hatası incelenmeli.");

        String result = testAgentService.analyze(
                AiTestModule.BUDGET,
                AiAnalysisType.FAILURE_ANALYSIS
        );

        ArgumentCaptor<String> captor =
                ArgumentCaptor.forClass(String.class);

        verify(geminiService).generateText(captor.capture());

        assertTrue(captor.getValue().contains("FAILED"));
        assertTrue(captor.getValue().contains("AssertionError"));
        assertTrue(result.contains("Bütçe hesaplama hatası"));
    }

    @Test
    void rapordaGercekTestSayilariBulunmali() {

        basariliButceRaporuHazirla();

        when(geminiService.generateText(anyString()))
                .thenReturn("Bütçe yönetimi değerlendirmesi");

        String result = testAgentService.analyze(
                AiTestModule.BUDGET,
                AiAnalysisType.REPORT
        );

        assertTrue(result.contains("Toplam test: 1"));
        assertTrue(result.contains("Başarılı: 1"));
        assertTrue(result.contains("Başarısız: 0"));
        assertTrue(result.contains("Bütçe yönetimi değerlendirmesi"));
        assertTrue(result.contains("doğrulanmamıştır"));
    }

    @Test
    void geminiHatasiYutulmamali() {

        basariliButceRaporuHazirla();

        when(geminiService.generateText(anyString()))
                .thenThrow(new IllegalStateException("API hatası"));

        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () ->
                        testAgentService.analyze(
                                AiTestModule.BUDGET,
                                AiAnalysisType.REPORT
                        ));

        assertEquals("API hatası", exception.getMessage());
    }

    @Test
    void junitIcinModulZorunlu() {
        assertThrows(IllegalArgumentException.class, () ->
                testAgentService.analyze(AiTestModule.ALL, AiAnalysisType.JUNIT_GENERATION));
        verifyNoInteractions(geminiService);
    }

    @Test
    void junitTaslagiKodBlogundanCikarilir() {
        basariliButceRaporuHazirla();
        String code = "package com.sceneflow.service; import org.junit.jupiter.api.Test; "
                + "class GeneratedServiceTest { @Test void kontrol() {} }";
        when(geminiService.generateText(contains("ExpenseServiceImpl")))
                .thenReturn("```java\n" + code + "\n```");
        assertEquals(code, testAgentService.analyze(AiTestModule.BUDGET, AiAnalysisType.JUNIT_GENERATION));
    }

    @Test
    void aciklamaJavaDosyasiOlarakSunulmaz() {
        basariliButceRaporuHazirla();
        when(geminiService.generateText(anyString())).thenReturn("Kaynak yetersiz");
        assertThrows(IllegalStateException.class, () ->
                testAgentService.analyze(AiTestModule.BUDGET, AiAnalysisType.JUNIT_GENERATION));
    }

    private void basariliButceRaporuHazirla() {

        TestReportSummary summary = new TestReportSummary(
                1, 1, 0, 0, 0, 1, 0,
                List.of(
                        new TestReportSummary.TestCaseResult(
                                "ExpenseServiceTest",
                                "harcamaOlusturulmali",
                                "PASSED",
                                ""
                        )
                )
        );

        when(testReportService.readReports(AiTestModule.BUDGET))
                .thenReturn(summary);
    }
}