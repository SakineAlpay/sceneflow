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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ExpenseE2ETest {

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
                .title("Bütçe Selenium Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Bütçe yönetimi E2E test projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000.00"))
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

    private String budgetUrl() {

        return baseUrl + "/director/projects/"
                + projectId + "/budget";
    }

    private void fillExpenseForm(
            String title,
            String category,
            String amount,
            String status) {

        driver.get(budgetUrl() + "/new");

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.id("title")))
                .sendKeys(title);

        new Select(driver.findElement(By.id("category")))
                .selectByValue(category);

        driver.findElement(By.id("amount"))
                .sendKeys(amount);

        new Select(driver.findElement(By.id("status")))
                .selectByValue(status);

        driver.findElement(By.id("recipient"))
                .sendKeys("Test Firması");

        driver.findElement(By.id("notes"))
                .sendKeys("Selenium test harcaması.");
    }

    private void submitForm() {

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("form button.primary-button")))
                .click();
    }

    private void createExpense(
            String title,
            String category,
            String amount,
            String status) {

        fillExpenseForm(title, category, amount, status);

        submitForm();

        wait.until(ExpectedConditions.urlToBe(budgetUrl()));

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.className("alert-success")));
    }

    private String getBudgetAmount(String cssSelector) {

        return driver.findElement(
                        By.cssSelector(cssSelector))
                .getText();
    }

    // TEST 1 - Proje detayından bütçe yönetimine geçme

    @Test
    void kullaniciButceYonetimineGidebilmeli() {

        driver.get(baseUrl + "/director/projects/" + projectId);

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector(".tool-card.green-card")))
                .click();

        wait.until(ExpectedConditions.urlToBe(budgetUrl()));

        assertTrue(driver.findElement(By.tagName("h1"))
                .getText().contains("Bütçe Yönetimi"));

        assertTrue(getBudgetAmount(".total-budget strong")
                .contains("100.000,00"));
    }

    // TEST 2 - Harcama oluşturma

    @Test
    void kullaniciHarcamaEkleyebilmeli() {

        createExpense(
                "Kamera Kiralama",
                "EQUIPMENT",
                "10000",
                "PENDING");

        assertTrue(driver.getPageSource()
                .contains("Kamera Kiralama"));

        assertEquals(1, driver.findElements(
                By.cssSelector(".expense-table tbody tr")).size());

        assertTrue(getBudgetAmount(".pending-budget strong")
                .contains("10.000,00"));

        assertTrue(getBudgetAmount(".available-budget strong")
                .contains("90.000,00"));
    }

    // TEST 3 - Ödenen ve bekleyen harcamalar

    @Test
    void butceHesaplamalariDogruGoruntulenmeli() {

        createExpense(
                "Oyuncu Ücreti",
                "CAST",
                "30000",
                "PAID");

        createExpense(
                "Kamera Kiralama",
                "EQUIPMENT",
                "20000",
                "PENDING");

        assertTrue(getBudgetAmount(".paid-budget strong")
                .contains("30.000,00"));

        assertTrue(getBudgetAmount(".pending-budget strong")
                .contains("20.000,00"));

        assertTrue(getBudgetAmount(".available-budget strong")
                .contains("50.000,00"));

        assertEquals(2, driver.findElements(
                By.cssSelector(".expense-table tbody tr")).size());
    }

    // TEST 4 - İptal edilen harcama

    @Test
    void iptalEdilenHarcamaButceyiEtkilememeli() {

        createExpense(
                "İptal Edilen Kiralama",
                "LOCATION",
                "15000",
                "CANCELLED");

        assertTrue(getBudgetAmount(".available-budget strong")
                .contains("100.000,00"));

        assertEquals("İptal Edildi",
                driver.findElement(
                                By.className("expense-status"))
                        .getText());
    }

    // TEST 5 - Bütçe aşımı uyarısı

    @Test
    void butceAsimindaUyariGosterilmeli() {

        createExpense(
                "Büyük Prodüksiyon Harcaması",
                "OTHER",
                "120000",
                "PAID");

        WebElement warning = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.className("alert-error")));

        assertTrue(warning.getText()
                .contains("Toplam bütçeniz aşıldı."));

        assertTrue(getBudgetAmount(".available-budget strong")
                .contains("-20.000,00"));
    }

    // TEST 6 - Harcamanın düzenlenmesi

    @Test
    void kullaniciHarcamayiDuzenleyebilmeli() {

        createExpense(
                "Kamera Kiralama",
                "EQUIPMENT",
                "10000",
                "PENDING");

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector(".expense-actions a")))
                .click();

        WebElement amountInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("amount")));

        amountInput.clear();
        amountInput.sendKeys("15000");

        new Select(driver.findElement(By.id("status")))
                .selectByValue("PAID");

        submitForm();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.className("alert-success")));

        assertTrue(getBudgetAmount(".paid-budget strong")
                .contains("15.000,00"));

        assertTrue(getBudgetAmount(".pending-budget strong")
                .contains("0,00"));

        assertTrue(getBudgetAmount(".available-budget strong")
                .contains("85.000,00"));

        assertEquals("Ödendi",
                driver.findElement(
                                By.className("expense-status"))
                        .getText());
    }

    // TEST 7 - Harcamanın silinmesi

    @Test
    void kullaniciHarcamayiSilebilmeli() {

        createExpense(
                "Silinecek Harcama",
                "EQUIPMENT",
                "10000",
                "PAID");

        wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector(".expense-actions .danger-button")))
                .click();

        wait.until(ExpectedConditions.alertIsPresent());

        driver.switchTo().alert().accept();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.className("alert-success")));

        assertTrue(driver.findElements(
                By.cssSelector(".expense-table tbody tr")).isEmpty());

        assertTrue(driver.findElement(
                By.className("empty-state")).isDisplayed());

        assertTrue(getBudgetAmount(".available-budget strong")
                .contains("100.000,00"));
    }

    @AfterEach
    void tearDown() {

        if (driver != null) {
            driver.quit();
        }
    }
}