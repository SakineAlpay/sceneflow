package com.sceneflow.service.impl;

import com.sceneflow.dto.BudgetSummary;
import com.sceneflow.dto.ExpenseRequest;
import com.sceneflow.entity.Expense;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.ExpenseStatus;
import com.sceneflow.repository.ExpenseRepository;
import com.sceneflow.service.ExpenseService;
import com.sceneflow.service.FilmProjectService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseServiceImpl implements ExpenseService {

    private final BudgetEstimator estimator;
    private final ExpenseRepository expenseRepository;
    private final FilmProjectService filmProjectService;

    @Override
    @Transactional
    public Expense createExpense(
            Long projectId,
            ExpenseRequest request,
            String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        validateExpense(request);

        Expense expense = Expense.builder()
                .filmProject(project)
                .title(request.getTitle().trim())
                .category(request.getCategory())
                .amount(request.getAmount())
                .expenseDate(request.getExpenseDate())
                .status(request.getStatus())
                .recipient(request.getRecipient())
                .notes(request.getNotes())
                .build();

        configureEstimate(expense, request);
        return expenseRepository.save(expense);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Expense> getExpenses(
            Long projectId,
            String email) {

        return amounts(projectId, filmProjectService.getProjectById(projectId, email));
    }

    private List<Expense> amounts(Long projectId, FilmProject project) {
        var rows = expenseRepository.findByFilmProjectIdOrderByExpenseDateDescIdDesc(projectId);
        if (rows.stream().noneMatch(BudgetEstimator::active)) return rows;
        return estimator.calculate(project, rows);
    }

    private void configureEstimate(Expense expense, ExpenseRequest request) {
        boolean automatic = request.isAutomatic() && request.getStatus() == ExpenseStatus.PENDING;
        expense.setAutomatic(automatic);
        expense.setUnitPrice(automatic ? request.getUnitPrice() : null);
        if (!automatic) return;
        switch (expense.getCategory()) {
            case CAST, CREW, EQUIPMENT -> expense.setUnitPrice(null);
            case CATERING, TRANSPORTATION -> {
                if (expense.getUnitPrice() == null || expense.getUnitPrice().signum() <= 0)
                    throw new IllegalArgumentException("Otomatik hesap için birim fiyat girin.");
            }
            default -> throw new IllegalArgumentException("Bu kategori için sabit tutar kullanın.");
        }
        var rows = expenseRepository.findByFilmProjectIdOrderByExpenseDateDescIdDesc(expense.getFilmProject().getId());
        if (rows.stream().anyMatch(row -> !java.util.Objects.equals(row.getId(), expense.getId())
                && row.getCategory() == expense.getCategory() && BudgetEstimator.active(row)))
            throw new IllegalArgumentException("Bu kategoride zaten otomatik bir tahmin var.");
    }

    @Override
    @Transactional(readOnly = true)
    public Expense getExpenseById(
            Long projectId,
            Long expenseId,
            String email) {

        var project = filmProjectService.getProjectById(projectId, email);
        var expense = stored(projectId,expenseId);
        if (!BudgetEstimator.active(expense)) return expense;
        return estimator.calculate(project, List.of(expense)).get(0);
    }

    private Expense editable(Long projectId, Long expenseId, String email) {
        filmProjectService.getProjectById(projectId,email);
        return stored(projectId, expenseId);
    }

    private Expense stored(Long projectId, Long expenseId) {
        return expenseRepository
                .findByIdAndFilmProjectId(expenseId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Harcama kaydı bulunamadı."));
    }

    @Override
    @Transactional
    public Expense updateExpense(
            Long projectId,
            Long expenseId,
            ExpenseRequest request,
            String email) {

        Expense expense =
                editable(projectId, expenseId, email);

        validateExpense(request);

        expense.setTitle(request.getTitle().trim());
        expense.setCategory(request.getCategory());
        expense.setAmount(request.getAmount());
        expense.setExpenseDate(request.getExpenseDate());
        expense.setStatus(request.getStatus());
        expense.setRecipient(request.getRecipient());
        expense.setNotes(request.getNotes());

        configureEstimate(expense, request);
        return expenseRepository.save(expense);
    }

    @Override
    @Transactional
    public void deleteExpense(
            Long projectId,
            Long expenseId,
            String email) {

        Expense expense =
                editable(projectId, expenseId, email);

        expenseRepository.delete(expense);
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetSummary getBudgetSummary(
            Long projectId,
            String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        List<Expense> expenses = amounts(projectId, project);

        BigDecimal paidAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;

        for (Expense expense : expenses) {

            if (expense.getStatus() == ExpenseStatus.PAID) {

                paidAmount = paidAmount.add(expense.getAmount());

            } else if (expense.getStatus() == ExpenseStatus.PENDING) {

                pendingAmount = pendingAmount.add(expense.getAmount());
            }
        }

        BigDecimal totalBudget = project.getTotalBudget();

        BigDecimal remainingBudget =
                totalBudget.subtract(paidAmount);

        BigDecimal availableBudget =
                remainingBudget.subtract(pendingAmount);

        boolean overBudget =
                availableBudget.compareTo(BigDecimal.ZERO) < 0;

        return new BudgetSummary(
                totalBudget,
                paidAmount,
                pendingAmount,
                remainingBudget,
                availableBudget,
                overBudget
        );
    }

    private void validateExpense(ExpenseRequest request) {

        if (request.getTitle() == null
                || request.getTitle().trim().length() < 2
                || request.getTitle().trim().length() > 150) {

            throw new IllegalArgumentException(
                    "Harcama adı 2-150 karakter arasında olmalıdır.");
        }

        if (request.getCategory() == null) {

            throw new IllegalArgumentException(
                    "Harcama kategorisi seçilmelidir.");
        }

        if (request.getAmount() == null
                || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Harcama tutarı sıfırdan büyük olmalıdır.");
        }

        if (request.getAmount().scale() > 2
                || request.getAmount().compareTo(
                new BigDecimal("9999999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "Geçerli bir harcama tutarı giriniz.");
        }

        if (request.getExpenseDate() == null) {

            throw new IllegalArgumentException(
                    "Harcama tarihi girilmelidir.");
        }

        if (request.getStatus() == null) {

            throw new IllegalArgumentException(
                    "Ödeme durumu seçilmelidir.");
        }

        if (request.getRecipient() != null
                && request.getRecipient().length() > 150) {

            throw new IllegalArgumentException(
                    "Alıcı bilgisi en fazla 150 karakter olabilir.");
        }

        if (request.getNotes() != null
                && request.getNotes().length() > 2000) {

            throw new IllegalArgumentException(
                    "Notlar en fazla 2000 karakter olabilir.");
        }
    }
}