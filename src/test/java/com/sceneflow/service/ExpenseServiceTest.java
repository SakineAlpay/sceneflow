package com.sceneflow.service;

import com.sceneflow.dto.BudgetSummary;
import com.sceneflow.dto.ExpenseRequest;
import com.sceneflow.entity.Expense;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.ExpenseCategory;
import com.sceneflow.enums.ExpenseStatus;
import com.sceneflow.repository.ExpenseRepository;
import com.sceneflow.service.impl.ExpenseServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private FilmProjectService filmProjectService;

    @InjectMocks
    private ExpenseServiceImpl expenseService;

    private FilmProject project;
    private ExpenseRequest request;
    private Expense expense;

    private final Long projectId = 1L;
    private final Long expenseId = 2L;
    private final String email = "yonetmen@example.com";

    @BeforeEach
    void setUp() {

        project = FilmProject.builder()
                .id(projectId)
                .title("Test Filmi")
                .totalBudget(new BigDecimal("100000.00"))
                .build();

        request = new ExpenseRequest();

        request.setTitle("Kamera Kiralama");
        request.setCategory(ExpenseCategory.EQUIPMENT);
        request.setAmount(new BigDecimal("10000.00"));
        request.setExpenseDate(LocalDate.now());
        request.setStatus(ExpenseStatus.PENDING);
        request.setRecipient("Kamera Firması");
        request.setNotes("Çekim ekipmanı kiralama.");

        expense = Expense.builder()
                .id(expenseId)
                .filmProject(project)
                .title(request.getTitle())
                .category(request.getCategory())
                .amount(request.getAmount())
                .expenseDate(request.getExpenseDate())
                .status(request.getStatus())
                .recipient(request.getRecipient())
                .notes(request.getNotes())
                .build();
    }

    // TEST 1 - Başarılı harcama oluşturma

    @Test
    void gecerliBilgilerleHarcamaOlusturulmali() {

        stubProject();

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Expense result = expenseService.createExpense(
                projectId, request, email);

        assertNotNull(result);
        assertEquals(project, result.getFilmProject());
        assertEquals("Kamera Kiralama", result.getTitle());
        assertEquals(ExpenseCategory.EQUIPMENT, result.getCategory());
        assertEquals(new BigDecimal("10000.00"), result.getAmount());
        assertEquals(ExpenseStatus.PENDING, result.getStatus());

        verify(expenseRepository).save(any(Expense.class));
    }

    // TEST 2 - Geçersiz harcama adı

    @Test
    void bosHarcamaAdiReddedilmeli() {

        request.setTitle(" ");

        assertInvalidExpense();
    }

    // TEST 3 - Kategori seçilmemesi

    @Test
    void bosKategoriReddedilmeli() {

        request.setCategory(null);

        assertInvalidExpense();
    }

    // TEST 4 - Negatif tutar

    @Test
    void negatifHarcamaTutariReddedilmeli() {

        request.setAmount(new BigDecimal("-500"));

        assertInvalidExpense();
    }

    // TEST 5 - Sıfır tutar

    @Test
    void sifirHarcamaTutariReddedilmeli() {

        request.setAmount(BigDecimal.ZERO);

        assertInvalidExpense();
    }

    // TEST 6 - Geçersiz ondalık basamak

    @Test
    void ikidenFazlaOndalikBasamakReddedilmeli() {

        request.setAmount(new BigDecimal("100.123"));

        assertInvalidExpense();
    }

    // TEST 7 - Harcama tarihi boş

    @Test
    void bosHarcamaTarihiReddedilmeli() {

        request.setExpenseDate(null);

        assertInvalidExpense();
    }

    // TEST 8 - Ödeme durumu boş

    @Test
    void bosOdemeDurumuReddedilmeli() {

        request.setStatus(null);

        assertInvalidExpense();
    }

    // TEST 9 - Alıcı bilgisi sınırı

    @Test
    void uzunAliciBilgisiReddedilmeli() {

        request.setRecipient("A".repeat(151));

        assertInvalidExpense();
    }

    // TEST 10 - Not uzunluğu sınırı

    @Test
    void uzunHarcamaNotlariReddedilmeli() {

        request.setNotes("A".repeat(2001));

        assertInvalidExpense();
    }

    // TEST 11 - Harcamaların listelenmesi

    @Test
    void harcamalarListelenmeli() {

        when(expenseRepository
                .findByFilmProjectIdOrderByExpenseDateDescIdDesc(projectId))
                .thenReturn(List.of(expense));

        List<Expense> result =
                expenseService.getExpenses(projectId, email);

        assertEquals(1, result.size());
        assertEquals("Kamera Kiralama", result.get(0).getTitle());

        verify(filmProjectService)
                .getProjectById(projectId, email);
    }

    // TEST 12 - Bulunamayan harcama

    @Test
    void bulunamayanHarcamaHataVermeli() {

        when(expenseRepository.findByIdAndFilmProjectId(
                99L, projectId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> expenseService.getExpenseById(
                        projectId, 99L, email));

        assertEquals(
                "Harcama kaydı bulunamadı.",
                exception.getMessage());
    }

    // TEST 13 - Harcamanın güncellenmesi

    @Test
    void harcamaGuncellenmeli() {

        when(expenseRepository.findByIdAndFilmProjectId(
                expenseId, projectId))
                .thenReturn(Optional.of(expense));

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        request.setAmount(new BigDecimal("15000.00"));
        request.setStatus(ExpenseStatus.PAID);

        Expense result = expenseService.updateExpense(
                projectId, expenseId, request, email);

        assertEquals(new BigDecimal("15000.00"), result.getAmount());
        assertEquals(ExpenseStatus.PAID, result.getStatus());

        verify(expenseRepository).save(expense);
    }

    // TEST 14 - Harcamanın silinmesi

    @Test
    void harcamaSilinmeli() {

        when(expenseRepository.findByIdAndFilmProjectId(
                expenseId, projectId))
                .thenReturn(Optional.of(expense));

        expenseService.deleteExpense(
                projectId, expenseId, email);

        verify(expenseRepository).delete(expense);
    }

    // TEST 15 - Bütçe hesaplamaları

    @Test
    void butceDogruHesaplanmali() {

        stubProject();

        stubExpenses(List.of(
                createExpense("30000.00", ExpenseStatus.PAID),
                createExpense("20000.00", ExpenseStatus.PENDING)
        ));

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, email);

        assertAmount("100000.00", summary.totalBudget());
        assertAmount("30000.00", summary.paidAmount());
        assertAmount("20000.00", summary.pendingAmount());
        assertAmount("70000.00", summary.remainingBudget());
        assertAmount("50000.00", summary.availableBudget());

        assertFalse(summary.overBudget());
    }

    // TEST 16 - İptal edilen harcamalar bütçeye dahil edilmemeli

    @Test
    void iptalEdilenHarcamaButceyiEtkilememeli() {

        stubProject();

        stubExpenses(List.of(
                createExpense("10000.00", ExpenseStatus.PAID),
                createExpense("50000.00", ExpenseStatus.CANCELLED)
        ));

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, email);

        assertAmount("10000.00", summary.paidAmount());
        assertAmount("0", summary.pendingAmount());
        assertAmount("90000.00", summary.availableBudget());

        assertFalse(summary.overBudget());
    }

    // TEST 17 - Bütçe aşımı

    @Test
    void butceAsimiTespitEdilmeli() {

        stubProject();

        stubExpenses(List.of(
                createExpense("70000.00", ExpenseStatus.PAID),
                createExpense("50000.00", ExpenseStatus.PENDING)
        ));

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, email);

        assertAmount("-20000.00", summary.availableBudget());

        assertTrue(summary.overBudget());
    }

    // TEST 18 - Harcama bulunmadığında

    @Test
    void harcamaOlmadigindaButceDegismemeli() {

        stubProject();

        stubExpenses(List.of());

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, email);

        assertAmount("0", summary.paidAmount());
        assertAmount("0", summary.pendingAmount());
        assertAmount("100000.00", summary.availableBudget());

        assertFalse(summary.overBudget());
    }

    // TEST 19 - Bütçenin tamamı kullanıldığında

    @Test
    void butceninTamamiKullanildigindaAsimOlmamali() {

        stubProject();

        stubExpenses(List.of(
                createExpense("100000.00", ExpenseStatus.PAID)
        ));

        BudgetSummary summary =
                expenseService.getBudgetSummary(projectId, email);

        assertAmount("0", summary.availableBudget());

        assertFalse(summary.overBudget());
    }

    // Yardımcı metotlar

    private void stubProject() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);
    }

    private void stubExpenses(List<Expense> expenses) {

        when(expenseRepository
                .findByFilmProjectIdOrderByExpenseDateDescIdDesc(projectId))
                .thenReturn(expenses);
    }

    private Expense createExpense(
            String amount, ExpenseStatus status) {

        return Expense.builder()
                .filmProject(project)
                .amount(new BigDecimal(amount))
                .status(status)
                .build();
    }

    private void assertInvalidExpense() {

        stubProject();

        assertThrows(IllegalArgumentException.class,
                () -> expenseService.createExpense(
                        projectId, request, email));

        verify(expenseRepository, never())
                .save(any(Expense.class));
    }

    private void assertAmount(String expected, BigDecimal actual) {

        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void harcamaAdi150KarakterdenUzunOlmamali() {

        request.setTitle("A".repeat(151));

        assertInvalidExpense();
    }

    @Test
    void ikiKarakterlikHarcamaAdiKabulEdilmeli() {

        stubProject();

        request.setTitle("AB");

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Expense result = expenseService.createExpense(
                projectId, request, email);

        assertEquals("AB", result.getTitle());
    }

    @Test
    void yuzElliKarakterlikHarcamaAdiKabulEdilmeli() {

        stubProject();

        request.setTitle("A".repeat(150));

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Expense result = expenseService.createExpense(
                projectId, request, email);

        assertEquals(150, result.getTitle().length());
    }

    @Test
    void maksimumTutariAsanHarcamaReddedilmeli() {

        request.setAmount(new BigDecimal("10000000000000.00"));

        assertInvalidExpense();
    }

    @Test
    void yuzElliKarakterlikAliciBilgisiKabulEdilmeli() {

        stubProject();

        request.setRecipient("A".repeat(150));

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Expense result = expenseService.createExpense(
                projectId, request, email);

        assertEquals(150, result.getRecipient().length());
    }

    @Test
    void ikiBinKarakterlikHarcamaNotuKabulEdilmeli() {

        stubProject();

        request.setNotes("A".repeat(2000));

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Expense result = expenseService.createExpense(
                projectId, request, email);

        assertEquals(2000, result.getNotes().length());
    }
}