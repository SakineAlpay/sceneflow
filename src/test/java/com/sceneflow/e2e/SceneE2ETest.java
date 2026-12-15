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
class SceneE2ETest {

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
                .title("Selenium Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Selenium E2E test projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("50000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        projectId = filmProjectRepository
                .saveAndFlush(project).getId();

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--no-sandbox");

        driver = new ChromeDriver(options);

        wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        login();
    }

    private void login() {

        driver.get(baseUrl + "/login");

        wait.until(ExpectedConditions
                        .visibilityOfElementLocated(By.id("email")))
                .sendKeys(email);

        driver.findElement(By.id("password"))
                .sendKeys("Test1234");

        driver.findElement(
                        By.cssSelector("button[type='submit']"))
                .click();

        wait.until(ExpectedConditions
                .urlContains("/director/dashboard"));
    }

    private String scenesUrl() {

        return baseUrl + "/director/projects/"
                + projectId + "/scenes";
    }

    private void createScene(int number, String title) {

        driver.get(scenesUrl() + "/new");

        wait.until(ExpectedConditions
                        .visibilityOfElementLocated(By.id("sceneNumber")))
                .sendKeys(String.valueOf(number));

        driver.findElement(By.id("title"))
                .sendKeys(title);

        driver.findElement(By.id("description"))
                .sendKeys("Tren istasyonunda gerçekleşen karşılaşma.");

        driver.findElement(By.id("location"))
                .sendKeys("Tren istasyonu");

        new Select(driver.findElement(By.id("timeOfDay")))
                .selectByValue("NIGHT");

        new Select(driver.findElement(By.id("sceneType")))
                .selectByValue("EXTERIOR");

        driver.findElement(By.id("estimatedDuration"))
                .sendKeys("45");

        new Select(driver.findElement(By.id("status")))
                .selectByValue("PLANNED");

        driver.findElement(
                        By.cssSelector("form button.primary-button"))
                .click();
    }

    @Test
    void kullaniciSahneOlusturabilmeli() {

        createScene(1, "Gizemli Karşılaşma");

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        assertTrue(driver.getPageSource()
                .contains("Gizemli Karşılaşma"));
    }

    @Test
    void kullaniciSahneDetayiniGorebilmeli() {

        createScene(1, "Gece Yolculuğu");

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        driver.findElement(By.cssSelector(
                ".scene-card-actions .primary-button")).click();

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(
                        By.className("scene-detail-card")));

        assertTrue(driver.getPageSource()
                .contains("Gece Yolculuğu"));

        assertTrue(driver.getPageSource()
                .contains("Tren istasyonu"));

        assertTrue(driver.getPageSource()
                .contains("45 dakika"));
    }

    @Test
    void kullaniciSahneDuzenleyebilmeli() {

        createScene(1, "İlk Sahne");

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        driver.findElement(By.cssSelector(
                ".scene-card-actions .secondary-button")).click();

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(By.id("title")));

        driver.findElement(By.id("title")).clear();

        driver.findElement(By.id("title"))
                .sendKeys("Güncellenmiş Sahne");

        driver.findElement(By.id("estimatedDuration")).clear();

        driver.findElement(By.id("estimatedDuration"))
                .sendKeys("60");

        new Select(driver.findElement(By.id("status")))
                .selectByValue("READY");

        driver.findElement(
                        By.cssSelector("form button.primary-button"))
                .click();

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        assertTrue(driver.getPageSource()
                .contains("Güncellenmiş Sahne"));

        assertTrue(driver.getPageSource()
                .contains("60 dakika"));
    }

    @Test
    void ayniSahneNumarasiReddedilmeli() {

        createScene(1, "Birinci Sahne");

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        createScene(1, "Tekrarlanan Sahne");

        wait.until(ExpectedConditions
                .visibilityOfElementLocated(
                        By.className("alert-error")));

        assertTrue(driver.getPageSource()
                .contains("Bu sahne numarası zaten kullanılmaktadır."));
    }

    @Test
    void kullaniciSahneSilebilmeli() {

        createScene(1, "Silinecek Sahne");

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        driver.findElement(By.cssSelector(
                ".scene-card-actions .primary-button")).click();

        wait.until(ExpectedConditions
                        .elementToBeClickable(By.className("danger-button")))
                .click();

        wait.until(ExpectedConditions.alertIsPresent()).accept();

        wait.until(ExpectedConditions.urlToBe(scenesUrl()));

        assertTrue(driver.getPageSource()
                .contains("Henüz sahne oluşturulmadı."));

        assertFalse(driver.getPageSource()
                .contains("Silinecek Sahne"));
    }

    @AfterEach
    void tearDown() {

        if (driver != null) {
            driver.quit();
        }
    }
}