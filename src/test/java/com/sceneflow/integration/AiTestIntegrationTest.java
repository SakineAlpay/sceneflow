package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.enums.AiTestModule;
import com.sceneflow.service.ai.GeminiService;
import com.sceneflow.service.ai.TestReportService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AiTestIntegrationTest {

    private static final String URL = "/director/ai-tests";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GeminiService geminiService;

    @MockitoBean
    private TestReportService testReportService;

    @BeforeEach
    void setUp() {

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

        when(testReportService.readReports(any(AiTestModule.class)))
                .thenReturn(summary);

        when(geminiService.isConfigured()).thenReturn(true);

        when(geminiService.getModel())
                .thenReturn("gemini-3.5-flash-lite");
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void yonetmenAiTestMerkeziniAcabilmeli() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(view().name("director/ai-tests/index"))
                .andExpect(model().attributeExists("summary"))
                .andExpect(model().attributeExists("modules"))
                .andExpect(model().attributeExists("analysisTypes"))
                .andExpect(model().attribute("aiConfigured", true));
    }

    @Test
    void girisYapmayanKullaniciErisememeli() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().is3xxRedirection());

        verifyNoInteractions(geminiService);
    }

    @Test
    @WithMockUser(roles = "CREW_MEMBER")
    void ekipUyesiAiTestMerkezineErisememeli() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isForbidden());

        verifyNoInteractions(geminiService);
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void csrfOlmadanAnalizYapilamamali() throws Exception {

        mockMvc.perform(post(URL + "/analyze")
                        .param("module", "BUDGET")
                        .param("analysisType", "REPORT"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(geminiService);
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void junitKoduModeleAktarilir() throws Exception {
        String code = "package com.sceneflow.service; import org.junit.jupiter.api.Test; "
                + "class GeneratedServiceTest { @Test void kontrol() {} }";
        when(geminiService.generateText(anyString())).thenReturn(code);
        mockMvc.perform(post(URL + "/analyze").with(csrf())
                        .param("module", "BUDGET")
                        .param("analysisType", "JUNIT_GENERATION"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("analysisResult", code));
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void testSenaryosuUretilebilmeli() throws Exception {

        when(geminiService.generateText(anyString()))
                .thenReturn("Yeni bütçe test senaryosu");

        mockMvc.perform(post(URL + "/analyze")
                        .with(csrf())
                        .param("module", "BUDGET")
                        .param("analysisType", "SCENARIO_GENERATION"))
                .andExpect(status().isOk())
                .andExpect(view().name("director/ai-tests/index"))
                .andExpect(model().attribute(
                        "analysisResult",
                        "Yeni bütçe test senaryosu"
                ));

        verify(geminiService).generateText(anyString());
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void eksikTestAnaliziYapilabilmeli() throws Exception {

        when(geminiService.generateText(anyString()))
                .thenReturn("Eksik sınır değer testi");

        mockMvc.perform(post(URL + "/analyze")
                        .with(csrf())
                        .param("module", "BUDGET")
                        .param("analysisType", "MISSING_TESTS"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "analysisResult",
                        "Eksik sınır değer testi"
                ));

        verify(geminiService).generateText(anyString());
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void tumProjedeSenaryoUretimiReddedilmeli() throws Exception {

        mockMvc.perform(post(URL + "/analyze")
                        .with(csrf())
                        .param("module", "ALL")
                        .param("analysisType", "SCENARIO_GENERATION"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attributeDoesNotExist("analysisResult"));

        verify(geminiService, never()).generateText(anyString());
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void basarisizTestYoksaBilgilendirmeGosterilmeli()
            throws Exception {

        mockMvc.perform(post(URL + "/analyze")
                        .with(csrf())
                        .param("module", "BUDGET")
                        .param("analysisType", "FAILURE_ANALYSIS"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("analysisResult"));

        verify(geminiService, never()).generateText(anyString());
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void geminiHatasiKullaniciyaGosterilmeli() throws Exception {

        when(geminiService.generateText(anyString()))
                .thenThrow(
                        new IllegalStateException("API kullanım kotası aşıldı.")
                );

        mockMvc.perform(post(URL + "/analyze")
                        .with(csrf())
                        .param("module", "BUDGET")
                        .param("analysisType", "REPORT"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "error",
                        "API kullanım kotası aşıldı."
                ))
                .andExpect(model().attributeDoesNotExist("analysisResult"));
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void gecersizModulReddedilmeli() throws Exception {

        mockMvc.perform(post(URL + "/analyze")
                        .with(csrf())
                        .param("module", "GECERSIZ")
                        .param("analysisType", "REPORT"))
                .andExpect(status().isBadRequest());

        verify(geminiService, never()).generateText(anyString());
    }
}