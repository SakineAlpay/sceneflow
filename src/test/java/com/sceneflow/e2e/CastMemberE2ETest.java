package com.sceneflow.e2e;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.User;
import com.sceneflow.enums.ProjectStatus;
import com.sceneflow.enums.Role;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class CastMemberE2ETest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private WebDriver driver;
    private WebDriverWait wait;

    private Long projectId;
    private String email;
    private String baseUrl;

    private static final long SLOW_MOTION_MS =
            Long.getLong("selenium.delay", 1500L);

    private void slowMotion() {
        try {
            Thread.sleep(SLOW_MOTION_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Bekleme kesintiye uğradı.", e);
        }
    }

    @BeforeEach
    void setUp() {

        baseUrl = "http://localhost:" + port;
        email = UUID.randomUUID() + "@example.com";

        User director = User.builder()
                .fullName("Selenium Test Yönetmeni")
                .email(email)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        director = userRepository.saveAndFlush(director);

        FilmProject project = FilmProject.builder()
                .title("Oyuncu Selenium Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Oyuncu E2E test projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        projectId = filmProjectRepository
                .saveAndFlush(project).getId();

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--no-sandbox");

        if (Boolean.getBoolean("selenium.headless")) {
            options.addArguments("--headless=new");
        }

        driver = new ChromeDriver(options);

        wait = new WebDriverWait(
                driver, Duration.ofSeconds(10));

        login();
    }

    private void login() {

        driver.get(baseUrl + "/login");
        slowMotion();

        wait.until(ExpectedConditions
                        .visibilityOfElementLocated(By.id("email")))
                .sendKeys(email);
        slowMotion();

        driver.findElement(By.id("password"))
                .sendKeys("Test1234");
        slowMotion();

        driver.findElement(
                        By.cssSelector("button[type='submit']"))
                .click();

        wait.until(ExpectedConditions
                .urlContains("/director/dashboard"));

        slowMotion();
    }

    private String castUrl() {

        return baseUrl + "/director/projects/"
                + projectId + "/cast";
    }

    private void fillCastForm(String name,
                              String character,
                              String dailyRate) {

        driver.get(castUrl() + "/new");
        slowMotion();

        wait.until(ExpectedConditions
                        .visibilityOfElementLocated(By.id("fullName")))
                .sendKeys(name);
        slowMotion();

        driver.findElement(By.id("characterName"))
                .sendKeys(character);
        slowMotion();

        driver.findElement(By.id("email"))
                .sendKeys("oyuncu@example.com");
        slowMotion();

        driver.findElement(By.id("phone"))
                .sendKeys("05550000000");
        slowMotion();

        driver.findElement(By.id("dailyRate"))
                .sendKeys(dailyRate);
        slowMotion();

        new Select(driver.findElement(By.id("status")))
                .selectByValue("CONFIRMED");
        slowMotion();

        driver.findElement(By.id("notes"))
                .sendKeys("Başrol oyuncusu.");
        slowMotion();
    }

    private void submitForm() {

        driver.findElement(
                        By.cssSelector("form button.primary-button"))
                .click();

        slowMotion();
    }

    private void createCastMember(String name,
                                  String character,
                                  String dailyRate) {

        fillCastForm(name, character, dailyRate);
        submitForm();

        wait.until(ExpectedConditions.urlToBe(castUrl()));
        slowMotion();
    }

    // TEST 1 - Oyuncu ekleme

    @Test
    void kullaniciOyuncuEkleyebilmeli() {

        createCastMember("Elif Yılmaz", "Zeynep", "7500");

        assertTrue(driver.getPageSource()
                .contains("Elif Yılmaz"));

        assertTrue(driver.getPageSource()
                .contains("Zeynep"));
    }

    // TEST 2 - Oyuncu detayları

    @Test
    void kullaniciOyuncuDetaylariniGorebilmeli() {

        createCastMember("Elif Yılmaz", "Zeynep", "7500");

        driver.findElement(By.cssSelector(
                        ".cast-card-actions .primary-button"))
                .click();

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(
                        By.className("cast-detail-card")));

        slowMotion();

        assertTrue(driver.getPageSource()
                .contains("Elif Yılmaz"));

        assertTrue(driver.getPageSource()
                .contains("oyuncu@example.com"));

        assertTrue(driver.getPageSource()
                .contains("Başrol oyuncusu."));
    }

    // TEST 3 - Oyuncu düzenleme

    @Test
    void kullaniciOyuncuDuzenleyebilmeli() {

        createCastMember("Elif Yılmaz", "Zeynep", "7500");

        driver.findElement(By.cssSelector(
                        ".cast-card-actions .secondary-button"))
                .click();

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(By.id("fullName")));

        slowMotion();

        driver.findElement(By.id("characterName")).clear();

        driver.findElement(By.id("characterName"))
                .sendKeys("Deniz");
        slowMotion();

        driver.findElement(By.id("dailyRate")).clear();

        driver.findElement(By.id("dailyRate"))
                .sendKeys("10000");
        slowMotion();

        new Select(driver.findElement(By.id("status")))
                .selectByValue("PLANNED");
        slowMotion();

        submitForm();

        wait.until(ExpectedConditions.urlToBe(castUrl()));
        slowMotion();

        assertTrue(driver.findElement(By.className("cast-character"))
                .getText().contains("Deniz"));

        assertTrue(driver.findElement(By.className("cast-rate"))
                .getText().contains("10.000,00"));

        assertEquals("Planlandı",
                driver.findElement(By.className("cast-status"))
                        .getText());
    }

    // TEST 4 - Negatif ücret kontrolü

    @Test
    void negatifGunlukUcretReddedilmeli() {

        fillCastForm("Elif Yılmaz", "Zeynep", "-500");

        submitForm();

        assertEquals(castUrl() + "/new",
                driver.getCurrentUrl());

        assertEquals("true",
                driver.findElement(By.id("dailyRate"))
                        .getDomProperty("willValidate"));

        assertNotNull(driver.findElement(By.id("dailyRate"))
                .getDomProperty("validationMessage"));

        assertFalse(driver.findElement(By.id("dailyRate"))
                .getDomProperty("validationMessage").isBlank());

        slowMotion();

        driver.get(castUrl());

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(
                        By.className("empty-state")));

        slowMotion();

        assertTrue(driver.getPageSource()
                .contains("Henüz oyuncu eklenmedi."));
    }

    // TEST 5 - Zorunlu alan kontrolü

    @Test
    void bosOyuncuAdiReddedilmeli() {

        fillCastForm("", "Zeynep", "7500");

        submitForm();

        assertEquals(castUrl() + "/new",
                driver.getCurrentUrl());

        assertFalse(driver.findElement(By.id("fullName"))
                .getDomProperty("validationMessage").isBlank());

        slowMotion();

        driver.get(castUrl());

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(
                        By.className("empty-state")));

        slowMotion();
    }

    // TEST 6 - Oyuncu silme

    @Test
    void kullaniciOyuncuSilebilmeli() {

        createCastMember(
                "Silinecek Oyuncu", "Zeynep", "7500");

        driver.findElement(By.cssSelector(
                        ".cast-card-actions .primary-button"))
                .click();

        wait.until(ExpectedConditions
                .elementToBeClickable(
                        By.className("danger-button")));

        slowMotion();

        driver.findElement(By.className("danger-button"))
                .click();

        wait.until(ExpectedConditions.alertIsPresent());

        slowMotion();

        driver.switchTo().alert().accept();

        wait.until(ExpectedConditions.urlToBe(castUrl()));

        slowMotion();

        assertTrue(driver.getPageSource()
                .contains("Henüz oyuncu eklenmedi."));

        assertFalse(driver.getPageSource()
                .contains("Silinecek Oyuncu"));
    }

    @AfterEach
    void tearDown() {

        if (driver != null) {
            try {
                slowMotion();
            } finally {
                driver.quit();
            }
        }
    }
}