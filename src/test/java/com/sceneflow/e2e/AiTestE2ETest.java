package com.sceneflow.e2e;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.entity.User;
import com.sceneflow.enums.AiTestModule;
import com.sceneflow.enums.Role;
import com.sceneflow.repository.UserRepository;
import com.sceneflow.service.ai.GeminiService;
import com.sceneflow.service.ai.TestReportService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@Import(TestcontainersConfiguration.class)
class AiTestE2ETest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private GeminiService geminiService;

    @MockitoBean
    private TestReportService testReportService;

    @TempDir
    Path downloadDirectory;

    private WebDriver driver;
    private WebDriverWait wait;

    private String baseUrl;
    private String email;

    @BeforeEach
    void setUp() {

        baseUrl = "http://localhost:" + port;

        email = UUID.randomUUID() + "@example.com";

        User director = User.builder()
                .fullName("AI Selenium Test Yöneticisi")
                .email(email)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        userRepository.saveAndFlush(director);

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

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--no-sandbox");

        options.setExperimentalOption("prefs", Map.of(
                "download.default_directory",
                downloadDirectory.toAbsolutePath().toString(),
                "download.prompt_for_download", false
        ));

        if (Boolean.getBoolean("selenium.headless")) {
            options.addArguments("--headless=new");
        }

        driver = new ChromeDriver(options);

        wait = new WebDriverWait(
                driver, Duration.ofSeconds(10)
        );

        login();
    }

    private void login() {

        driver.get(baseUrl + "/login");

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("email")
                )
        ).sendKeys(email);

        driver.findElement(By.id("password"))
                .sendKeys("Test1234");

        driver.findElement(
                By.cssSelector("button[type='submit']")
        ).click();

        wait.until(
                ExpectedConditions.urlContains("/director/dashboard")
        );
    }

    private void openAiTestCenter() {

        driver.get(baseUrl + "/director/ai-tests");

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("module")
                )
        );
    }

    private void analyze(String module, String analysisType) {

        new Select(driver.findElement(By.id("module")))
                .selectByValue(module);

        new Select(driver.findElement(By.id("analysisType")))
                .selectByValue(analysisType);

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.className("analyze-button")
                )
        ).click();

        wait.until(
                ExpectedConditions.urlContains("/ai-tests/analyze")
        );
    }

    @Test
    void kullaniciAiTestMerkezineGidebilmeli() {

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.cssSelector(
                                "nav a[href='/director/ai-tests']"
                        )
                )
        ).click();

        wait.until(
                ExpectedConditions.urlContains("/director/ai-tests")
        );

        assertTrue(driver.findElement(By.tagName("h1"))
                .getText().contains("AI Test Merkezi"));

        assertEquals("1", driver.findElement(
                By.cssSelector(".total-stat strong")
        ).getText());

        assertEquals("1", driver.findElement(
                By.cssSelector(".passed-stat strong")
        ).getText());
    }

    @Test
    void kullaniciTestSenaryosuUretebilmeli() {

        when(geminiService.generateText(anyString()))
                .thenReturn("Yeni bütçe test senaryosu");

        openAiTestCenter();

        analyze("BUDGET", "SCENARIO_GENERATION");

        String result = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("analysisResult")
                )
        ).getText();

        assertEquals("Yeni bütçe test senaryosu", result);
    }

    @Test
    void junitTaslagiJavaOlarakIndirilmeli() throws Exception {
        String code = "package com.sceneflow.service; import org.junit.jupiter.api.Test; "
                + "class GeneratedServiceTest { @Test void kontrol() {} }";
        when(geminiService.generateText(anyString())).thenReturn(code);
        openAiTestCenter();
        analyze("BUDGET", "JUNIT_GENERATION");
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector(".ai-result-actions button"))).click();
        Path file = downloadDirectory.resolve("GeneratedServiceTest.java");
        wait.until(browser -> Files.isRegularFile(file));
        assertEquals(code, Files.readString(file));
    }

    @Test
    void kullaniciTestRaporunuIndirebilmeli() throws Exception {

        when(geminiService.generateText(anyString()))
                .thenReturn("Bütçe test değerlendirmesi");

        openAiTestCenter();

        analyze("BUDGET", "REPORT");

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("analysisResult")
                )
        );

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.cssSelector(
                                ".ai-result-actions button"
                        )
                )
        ).click();

        Path report = downloadDirectory.resolve(
                "SceneFlow_AI_Test_Raporu.txt"
        );

        wait.until(browser -> Files.isRegularFile(report));

        String content = Files.readString(report);

        assertTrue(content.contains("Toplam test: 1"));

        assertTrue(
                content.contains("Bütçe test değerlendirmesi")
        );
    }

    @Test
    void geminiHatasiEkrandaGosterilmeli() {

        when(geminiService.generateText(anyString()))
                .thenThrow(
                        new IllegalStateException("API kullanım kotası aşıldı.")
                );

        openAiTestCenter();

        analyze("BUDGET", "REPORT");

        String error = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector(".ai-analysis-card .alert-error")
                )
        ).getText();

        assertTrue(error.contains("API kullanım kotası aşıldı."));
    }

    @Test
    void apiAnahtariYoksaAnalizButonuPasifOlmali() {

        when(geminiService.isConfigured()).thenReturn(false);

        openAiTestCenter();

        WebElement analyzeButton = driver.findElement(
                By.className("analyze-button")
        );

        assertFalse(analyzeButton.isEnabled());

        assertTrue(driver.findElement(
                By.className("ai-connection")
        ).getText().contains("tanımlı değil"));

        verify(geminiService, never()).generateText(anyString());
    }

    @AfterEach
    void tearDown() {

        if (driver != null) {
            driver.quit();
        }
    }
}