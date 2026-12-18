package com.sceneflow.e2e;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.Scene;
import com.sceneflow.entity.User;
import com.sceneflow.enums.*;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.repository.SceneRepository;
import com.sceneflow.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ShootingScheduleE2ETest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private SceneRepository sceneRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private WebDriver driver;
    private WebDriverWait wait;

    private Long projectId;
    private Long sceneId;

    private String email;
    private String baseUrl;

    private LocalDate shootingDate;

    @BeforeEach
    void setUp() {

        baseUrl = "http://localhost:" + port;

        email = UUID.randomUUID() + "@example.com";

        shootingDate = LocalDate.now().plusDays(5);

        User director = User.builder()
                .fullName("Selenium Test Yönetmeni")
                .email(email)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        director = userRepository.saveAndFlush(director);

        FilmProject project = FilmProject.builder()
                .title("Çekim Takvimi Selenium Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Çekim takvimi E2E test projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        project = filmProjectRepository.saveAndFlush(project);

        projectId = project.getId();

        Scene scene = Scene.builder()
                .filmProject(project)
                .sceneNumber(1)
                .title("Gizemli Karşılaşma")
                .description("İki karakterin karşılaşması.")
                .location("Tren istasyonu")
                .timeOfDay(TimeOfDay.DAY)
                .sceneType(SceneType.EXTERIOR)
                .estimatedDuration(120)
                .status(SceneStatus.PLANNED)
                .build();

        sceneId = sceneRepository.saveAndFlush(scene).getId();

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--no-sandbox");

        if (Boolean.getBoolean("selenium.headless")) {
            options.addArguments("--headless=new");
        }

        driver = new ChromeDriver(options);

        wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        login();
    }

    private void login() {

        driver.get(baseUrl + "/login");

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.id("email")))
                .sendKeys(email);

        driver.findElement(By.id("password"))
                .sendKeys("Test1234");

        driver.findElement(By.cssSelector("button[type='submit']"))
                .click();

        wait.until(ExpectedConditions.urlContains(
                "/director/dashboard"));
    }

    private String scheduleUrl() {

        return baseUrl + "/director/projects/"
                + projectId + "/schedule";
    }

    private void setDateTime(String inputId, int hour) {

        WebElement input = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id(inputId)));

        String dateTime = shootingDate
                .atTime(hour, 0)
                .format(DateTimeFormatter.ofPattern(
                        "yyyy-MM-dd'T'HH:mm"));

        JavascriptExecutor js = (JavascriptExecutor) driver;

        js.executeScript("""
                arguments[0].value = arguments[1];
                arguments[0].dispatchEvent(
                    new Event('input', { bubbles: true }));
                arguments[0].dispatchEvent(
                    new Event('change', { bubbles: true }));
                """, input, dateTime);

        assertEquals(dateTime, input.getDomProperty("value"));
    }

    private void fillScheduleForm(
            int startHour,
            int endHour,
            String status,
            String notes) {

        driver.get(scheduleUrl() + "/new");

        WebElement sceneSelect = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("sceneId")));

        new Select(sceneSelect)
                .selectByValue(sceneId.toString());

        setDateTime("startAt", startHour);
        setDateTime("endAt", endHour);

        new Select(driver.findElement(By.id("status")))
                .selectByValue(status);

        driver.findElement(By.id("notes"))
                .sendKeys(notes);
    }

    private void submitForm() {

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("form button.primary-button")))
                .click();
    }

    private void createSchedule(
            int startHour,
            int endHour,
            String notes) {

        fillScheduleForm(startHour, endHour, "PLANNED", notes);

        submitForm();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.className("alert-success")));
    }

    // TEST 1 - Proje detayından çekim takvimine erişme

    @Test
    void kullaniciCekimTakvimineGidebilmeli() {

        driver.get(baseUrl + "/director/projects/" + projectId);

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector(".tool-card.yellow-card")))
                .click();

        wait.until(ExpectedConditions.urlToBe(scheduleUrl()));

        assertTrue(driver.findElement(By.tagName("h1"))
                .getText().contains("Çekim Takvimi"));

        assertTrue(driver.findElement(By.className("calendar-grid"))
                .isDisplayed());
    }

    // TEST 2 - Yeni çekim planı oluşturma

    @Test
    void kullaniciCekimPlaniOlusturabilmeli() {

        createSchedule(10, 12, "İlk çekim hazırlıkları.");

        WebElement calendarEvent = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.className("calendar-event")));

        assertTrue(calendarEvent.getText()
                .contains("Gizemli Karşılaşma"));

        assertEquals(1,
                driver.findElements(
                        By.className("schedule-list-card")).size());

        assertTrue(driver.getPageSource()
                .contains("İlk çekim hazırlıkları."));
    }

    // TEST 3 - Başlangıç ve bitiş zamanı doğrulaması

    @Test
    void gecersizZamanAraligiHataVermeli() {

        fillScheduleForm(
                15, 10, "PLANNED", "Geçersiz çekim planı.");

        submitForm();

        WebElement error = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.className("alert-error")));

        assertEquals(
                "Bitiş zamanı başlangıç zamanından sonra olmalıdır.",
                error.getText());
    }

    // TEST 4 - Çakışan çekim planı

    @Test
    void cakisanCekimPlaniOlusturulamamali() {

        createSchedule(10, 12, "İlk çekim.");

        fillScheduleForm(
                11, 13, "PLANNED", "Çakışan çekim.");

        submitForm();

        WebElement error = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.className("alert-error")));

        assertEquals(
                "Belirtilen zaman aralığında başka bir çekim bulunmaktadır.",
                error.getText());
    }

    // TEST 5 - Çekim planını düzenleme

    @Test
    void kullaniciCekimPlaniniDuzenleyebilmeli() {

        createSchedule(10, 12, "İlk çekim notları.");

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector(".schedule-actions a")))
                .click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.id("status")));

        new Select(driver.findElement(By.id("status")))
                .selectByValue("COMPLETED");

        WebElement notesInput = driver.findElement(By.id("notes"));

        notesInput.clear();
        notesInput.sendKeys("Çekim başarıyla tamamlandı.");

        submitForm();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.className("alert-success")));

        assertEquals("Tamamlandı",
                driver.findElement(By.cssSelector(
                                ".schedule-list-card .scene-status"))
                        .getText());

        assertTrue(driver.getPageSource()
                .contains("Çekim başarıyla tamamlandı."));

        assertEquals("1", driver.findElement(
                By.cssSelector(".completed-stat strong")).getText());
    }

    // TEST 6 - Çekim planını silme

    @Test
    void kullaniciCekimPlaniniSilebilmeli() {

        createSchedule(10, 12, "Silinecek çekim.");

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector(".schedule-actions .danger-button")))
                .click();

        wait.until(ExpectedConditions.alertIsPresent());

        driver.switchTo().alert().accept();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.className("alert-success")));

        assertTrue(driver.findElements(
                By.className("schedule-list-card")).isEmpty());

        assertTrue(driver.findElement(By.className("empty-state"))
                .isDisplayed());

        assertEquals("0", driver.findElement(
                By.cssSelector(".total-stat strong")).getText());
    }

    // TEST 7 - Takvimde aylar arasında gezinme

    @Test
    void kullaniciAylarArasindaGecisYapabilmeli() {

        YearMonth currentMonth = YearMonth.from(shootingDate);

        driver.get(scheduleUrl() + "?month=" + currentMonth);

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("a[aria-label='Sonraki ay']")))
                .click();

        wait.until(ExpectedConditions.urlContains(
                "month=" + currentMonth.plusMonths(1)));

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("a[aria-label='Önceki ay']")))
                .click();

        wait.until(ExpectedConditions.urlContains(
                "month=" + currentMonth));

        assertEquals(42, driver.findElements(
                By.className("calendar-day")).size());
    }

    @AfterEach
    void tearDown() {

        if (driver != null) {
            driver.quit();
        }
    }
}