package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.BudgetSummary;
import com.sceneflow.dto.ExpenseRequest;
import com.sceneflow.entity.Expense;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.User;
import com.sceneflow.enums.*;
import com.sceneflow.repository.*;
import com.sceneflow.service.ExpenseService;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ExpenseIntegrationTest {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private Long projectId;
    private Long otherProjectId;

    private String directorEmail;
    private String otherDirectorEmail;

    private ExpenseRequest request;

    @BeforeEach
    void setUp() {

        directorEmail = UUID.randomUUID() + "@example.com";
        otherDirectorEmail = UUID.randomUUID() + "@example.com";

        User director = createDirector(directorEmail);
        User otherDirector = createDirector(otherDirectorEmail);

        projectId = createProject(director).getId();
        otherProjectId = createProject(otherDirector).getId();

        request = createRequest(
                "Kamera Kiralama",
                "10000.00",
                ExpenseStatus.PENDING);
    }

    // TEST 1 - Harcamanın veritabanına kaydedilmesi

    @Test
    void harcamaVeritabaninaKaydedilmeli() {

        Expense saved = expenseService.createExpense(
                projectId, request, directorEmail);

        expenseRepository.flush();
        entityManager.clear();

        Expense found = expenseRepository
                .findById(saved.getId())
                .orElseThrow();

        assertNotNull(found.getId());
        assertEquals(projectId, found.getFilmProject().getId());
        assertEquals("Kamera Kiralama", found.getTitle());
        assertEquals(ExpenseCategory.EQUIPMENT, found.getCategory());
        assertEquals(ExpenseStatus.PENDING, found.getStatus());

        assertAmount("10000.00", found.getAmount());
    }

    // TEST 2 - Harcamaların tarihe göre listelenmesi

    @Test
    void harcamalarTarihSirasiylaListelenmeli() {

        ExpenseRequest firstRequest = createRequest(
                "İlk Harcama", "5000", ExpenseStatus.PAID);

        firstRequest.setExpenseDate(LocalDate.now().minusDays(2));

        ExpenseRequest secondRequest = createRequest(
                "Son Harcama", "10000", ExpenseStatus.PENDING);

        expenseService.createExpense(
                projectId, firstRequest, directorEmail);

        expenseService.createExpense(
                projectId, secondRequest, directorEmail);

        List<Expense> expenses =
                expenseService.getExpenses(projectId, directorEmail);

        assertEquals(2, expenses.size());
        assertEquals("Son Harcama", expenses.get(0).getTitle());
        assertEquals("İlk Harcama", expenses.get(1).getTitle());
    }

    // TEST 3 - Harcamanın güncellenmesi

    @Test
    void harcamaVeritabanindaGuncellenmeli() {

        Expense saved = expenseService.createExpense(
                projectId, request, directorEmail);

        request.setTitle("Kamera ve Işık Kiralama");
        request.setAmount(new BigDecimal("15000.00"));
        request.setStatus(ExpenseStatus.PAID);

        expenseService.updateExpense(
                projectId, saved.getId(), request, directorEmail);

        expenseRepository.flush();
        entityManager.clear();

        Expense updated = expenseRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals("Kamera ve Işık Kiralama", updated.getTitle());
        assertEquals(ExpenseStatus.PAID, updated.getStatus());

        assertAmount("15000.00", updated.getAmount());
    }

    // TEST 4 - Harcama silme

    @Test
    void harcamaVeritabanindanSilinmeli() {

        Expense saved = expenseService.createExpense(
                projectId, request, directorEmail);

        Long expenseId = saved.getId();

        expenseService.deleteExpense(
                projectId, expenseId, directorEmail);

        expenseRepository.flush();
        entityManager.clear();

        assertFalse(expenseRepository.existsById(expenseId));
    }

    // TEST 5 - Bütçe özeti hesaplama

    @Test
    void butceOzetiDogruHesaplanmali() {

        expenseService.createExpense(
                projectId,
                createRequest("Oyuncu Ücreti", "30000",
                        ExpenseStatus.PAID),
                directorEmail);

        expenseService.createExpense(
                projectId,
                createRequest("Ekipman", "20000",
                        ExpenseStatus.PENDING),
                directorEmail);

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, directorEmail);

        assertAmount("100000", summary.totalBudget());
        assertAmount("30000", summary.paidAmount());
        assertAmount("20000", summary.pendingAmount());
        assertAmount("70000", summary.remainingBudget());
        assertAmount("50000", summary.availableBudget());

        assertFalse(summary.overBudget());
    }

    // TEST 6 - İptal edilen harcamalar

    @Test
    void iptalEdilenHarcamalarButceyeDahilEdilmemeli() {

        expenseService.createExpense(
                projectId,
                createRequest("İptal Edilen Harcama", "50000",
                        ExpenseStatus.CANCELLED),
                directorEmail);

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, directorEmail);

        assertAmount("0", summary.paidAmount());
        assertAmount("0", summary.pendingAmount());
        assertAmount("100000", summary.availableBudget());

        assertFalse(summary.overBudget());
    }

    // TEST 7 - Bütçe aşımı

    @Test
    void butceAsimiTespitEdilmeli() {

        expenseService.createExpense(
                projectId,
                createRequest("Prodüksiyon Harcaması", "120000",
                        ExpenseStatus.PAID),
                directorEmail);

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, directorEmail);

        assertTrue(summary.overBudget());

        assertAmount("-20000", summary.availableBudget());
    }

    // TEST 8 - Başka yönetmenin harcamalarına erişim

    @Test
    void baskaYonetmenHarcamalariGorememeli() {

        expenseService.createExpense(
                projectId, request, directorEmail);

        assertThrows(
                IllegalArgumentException.class,
                () -> expenseService.getExpenses(
                        projectId, otherDirectorEmail));
    }

    // TEST 9 - Başka projeye ait harcamayı düzenleme

    @Test
    void baskaProjeyeAitHarcamaDuzenlenememeli() {

        Expense saved = expenseService.createExpense(
                projectId, request, directorEmail);

        assertThrows(
                IllegalArgumentException.class,
                () -> expenseService.updateExpense(
                        otherProjectId,
                        saved.getId(),
                        request,
                        otherDirectorEmail));
    }

    // TEST 10 - Projelerin bütçeleri birbirinden bağımsız olmalı

    @Test
    void projeButceleriBirbirindenBagimsizOlmali() {

        expenseService.createExpense(
                projectId,
                createRequest("Birinci Proje Harcaması", "20000",
                        ExpenseStatus.PAID),
                directorEmail);

        expenseService.createExpense(
                otherProjectId,
                createRequest("İkinci Proje Harcaması", "30000",
                        ExpenseStatus.PAID),
                otherDirectorEmail);

        BudgetSummary firstSummary =
                expenseService.getBudgetSummary(
                        projectId, directorEmail);

        BudgetSummary secondSummary =
                expenseService.getBudgetSummary(
                        otherProjectId, otherDirectorEmail);

        assertAmount("80000", firstSummary.availableBudget());
        assertAmount("70000", secondSummary.availableBudget());
    }

    // TEST 11 - Silme işleminden sonra bütçe güncellenmeli

    @Test
    void harcamaSilindigindeButceGuncellenmeli() {

        Expense saved = expenseService.createExpense(
                projectId, request, directorEmail);

        assertAmount("90000",
                expenseService.getBudgetSummary(
                        projectId, directorEmail).availableBudget());

        expenseService.deleteExpense(
                projectId, saved.getId(), directorEmail);

        expenseRepository.flush();

        assertAmount("100000",
                expenseService.getBudgetSummary(
                        projectId, directorEmail).availableBudget());
    }

    // TEST 12 - Geçersiz harcama tutarı

    @Test
    void negatifHarcamaVeritabaninaKaydedilememeli() {

        request.setAmount(new BigDecimal("-5000"));

        assertThrows(
                IllegalArgumentException.class,
                () -> expenseService.createExpense(
                        projectId, request, directorEmail));

        assertEquals(0,
                expenseRepository.countByFilmProjectId(projectId));
    }

    @Test
    void baskaProjeyeAitHarcamaSilinememeli() {

        Expense saved = expenseService.createExpense(
                projectId,
                request,
                directorEmail
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> expenseService.deleteExpense(
                        otherProjectId,
                        saved.getId(),
                        otherDirectorEmail
                )
        );

        assertTrue(
                expenseRepository.findById(saved.getId()).isPresent()
        );

        assertEquals(
                1,
                expenseRepository.countByFilmProjectId(projectId)
        );
    }

    // Yardımcı metotlar

    private User createDirector(String email) {

        User director = User.builder()
                .fullName("Test Yönetmeni")
                .email(email)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        return userRepository.saveAndFlush(director);
    }

    private FilmProject createProject(User director) {

        FilmProject project = FilmProject.builder()
                .title("Bütçe Integration Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Bütçe yönetimi test projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000.00"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        return filmProjectRepository.saveAndFlush(project);
    }

    private ExpenseRequest createRequest(
            String title, String amount, ExpenseStatus status) {

        ExpenseRequest expenseRequest = new ExpenseRequest();

        expenseRequest.setTitle(title);
        expenseRequest.setCategory(ExpenseCategory.EQUIPMENT);
        expenseRequest.setAmount(new BigDecimal(amount));
        expenseRequest.setExpenseDate(LocalDate.now());
        expenseRequest.setStatus(status);
        expenseRequest.setRecipient("Test Firması");
        expenseRequest.setNotes("Test harcaması.");

        return expenseRequest;
    }

    private void assertAmount(String expected, BigDecimal actual) {

        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}