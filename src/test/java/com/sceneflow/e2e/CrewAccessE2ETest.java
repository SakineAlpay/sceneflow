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
class CrewAccessE2ETest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired private com.sceneflow.repository.CastMemberRepository actors;
    @Autowired private com.sceneflow.repository.SceneRepository scenes;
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


    @AfterEach void closeBrowser() {
        if(driver!=null) driver.quit();
    }

    @Test void directorAssignsAndActorSeesOnlyTheirScene() {
        String worker=UUID.randomUUID()+"@example.com";
        userRepository.saveAndFlush(User.builder().fullName("Ekip Test").email(worker)
                .password(passwordEncoder.encode("Test1234")).role(Role.CREW_MEMBER).active(true).build());
        var film=filmProjectRepository.findById(projectId).orElseThrow();
        var actor=actors.saveAndFlush(com.sceneflow.entity.CastMember.builder().filmProject(film)
                .fullName("Ekip Test").email(worker).characterName("Ada").dailyRate(BigDecimal.TEN).build());
        for(int n=1;n<=2;n++) scenes.saveAndFlush(com.sceneflow.entity.Scene.builder()
                .filmProject(film).sceneNumber(n).title("SahneTest"+n).location("Ev").description("Test")
                .sceneType(com.sceneflow.enums.SceneType.INTERIOR).timeOfDay(com.sceneflow.enums.TimeOfDay.DAY)
                .estimatedDuration(5).build());
        driver.get(baseUrl+"/director/projects/"+projectId+"/cast/"+actor.getId());
        wait.until(ExpectedConditions.elementToBeClickable(By.id("manageAccess"))).click();
        wait.until(ExpectedConditions.elementToBeClickable(By.name("sceneIds"))).click();
        driver.findElement(By.id("saveAccess")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("revokeAccess")));
        driver.findElement(By.cssSelector("form[action$='/logout'] button")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email"))).sendKeys(worker);
        driver.findElement(By.id("password")).sendKeys("Test1234");
        driver.findElement(By.cssSelector("button[type='submit']")).click();
        wait.until(ExpectedConditions.urlContains("/crew/dashboard"));
        String content=wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".task"))).getText();
        assertTrue(content.contains("SahneTest1"));
        assertFalse(content.contains("SahneTest2"));
        assertTrue(content.contains("Ada"));
        for(String tab:java.util.List.of("scenes","schedule","account","dashboard")){
            String url="/crew/"+tab;
            driver.findElement(By.cssSelector("nav a[href='"+url+"']")).click();
            wait.until(ExpectedConditions.urlToBe(baseUrl+url));
            wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector("nav a.active[href='"+url+"']")));
            String body=driver.findElement(By.tagName("main")).getText();
            assertFalse(body.contains("SahneTest2"));
            if(tab.equals("scenes")) assertTrue(body.contains("SahneTest1"));
            if(tab.equals("account")) assertTrue(body.contains(worker));
        }
    }
}
