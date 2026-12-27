package com.sceneflow.controller;

import com.sceneflow.dto.BudgetSummary;
import com.sceneflow.dto.ExpenseRequest;
import com.sceneflow.entity.Expense;
import com.sceneflow.enums.ExpenseCategory;
import com.sceneflow.enums.ExpenseStatus;
import com.sceneflow.service.ExpenseService;
import com.sceneflow.service.FilmProjectService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/projects/{projectId}/budget")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final FilmProjectService filmProjectService;

    @GetMapping
    public String listExpenses(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        List<Expense> expenses = expenseService.getExpenses(
                projectId, principal.getName());

        BudgetSummary summary = expenseService.getBudgetSummary(
                projectId, principal.getName());

        Map<ExpenseCategory, BigDecimal> categoryTotals =
                new LinkedHashMap<>();

        for (ExpenseCategory category : ExpenseCategory.values()) {
            categoryTotals.put(category, BigDecimal.ZERO);
        }

        for (Expense expense : expenses) {

            if (expense.getStatus() != ExpenseStatus.CANCELLED) {

                ExpenseCategory category = expense.getCategory();

                categoryTotals.put(category,
                        categoryTotals.get(category)
                                .add(expense.getAmount()));
            }
        }

        BigDecimal committedAmount = summary.paidAmount()
                .add(summary.pendingAmount());

        BigDecimal usagePercentage = BigDecimal.ZERO;

        if (summary.totalBudget().compareTo(BigDecimal.ZERO) > 0) {

            usagePercentage = committedAmount
                    .multiply(BigDecimal.valueOf(100))
                    .divide(summary.totalBudget(),
                            2, RoundingMode.HALF_UP);

        } else if (committedAmount.compareTo(BigDecimal.ZERO) > 0) {

            usagePercentage = BigDecimal.valueOf(100);
        }

        model.addAttribute("expenses", expenses);
        model.addAttribute("summary", summary);
        model.addAttribute("categoryTotals", categoryTotals);
        model.addAttribute("committedAmount", committedAmount);
        model.addAttribute("usagePercentage", usagePercentage);
        model.addAttribute("progressWidth",
                usagePercentage.min(BigDecimal.valueOf(100)));

        return "director/budget/list";
    }

    @GetMapping("/new")
    public String createExpensePage(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("expenseRequest", new ExpenseRequest());
        model.addAttribute("editing", false);

        return "director/budget/form";
    }

    @PostMapping("/new")
    public String createExpense(
            @PathVariable Long projectId,
            @Valid @ModelAttribute("expenseRequest")
            ExpenseRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("editing", false);

        if (bindingResult.hasErrors()) {
            return "director/budget/form";
        }

        try {

            expenseService.createExpense(
                    projectId, request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Harcama başarıyla eklendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/budget/form";
        }
    }

    @GetMapping("/{expenseId}/edit")
    public String editExpensePage(
            @PathVariable Long projectId,
            @PathVariable Long expenseId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        Expense expense = expenseService.getExpenseById(
                projectId, expenseId, principal.getName());

        ExpenseRequest request = new ExpenseRequest();

        request.setTitle(expense.getTitle());
        request.setCategory(expense.getCategory());
        request.setAmount(expense.getAmount());
        request.setAutomatic(Boolean.TRUE.equals(expense.getAutomatic()));
        request.setUnitPrice(expense.getUnitPrice());
        request.setExpenseDate(expense.getExpenseDate());
        request.setStatus(expense.getStatus());
        request.setRecipient(expense.getRecipient());
        request.setNotes(expense.getNotes());

        model.addAttribute("expenseRequest", request);
        model.addAttribute("expenseId", expenseId);
        model.addAttribute("editing", true);

        return "director/budget/form";
    }

    @PostMapping("/{expenseId}/edit")
    public String updateExpense(
            @PathVariable Long projectId,
            @PathVariable Long expenseId,
            @Valid @ModelAttribute("expenseRequest")
            ExpenseRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("expenseId", expenseId);
        model.addAttribute("editing", true);

        if (bindingResult.hasErrors()) {
            return "director/budget/form";
        }

        try {

            expenseService.updateExpense(
                    projectId, expenseId,
                    request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Harcama başarıyla güncellendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/budget/form";
        }
    }

    @PostMapping("/{expenseId}/delete")
    public String deleteExpense(
            @PathVariable Long projectId,
            @PathVariable Long expenseId,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            expenseService.deleteExpense(
                    projectId, expenseId, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Harcama başarıyla silindi.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return redirectToList(projectId);
    }

    private void addProject(
            Model model, Long projectId, String email) {

        model.addAttribute("project",
                filmProjectService.getProjectById(projectId, email));

        model.addAttribute("projectId", projectId);
    }

    private void prepareForm(
            Model model, Long projectId, String email) {

        addProject(model, projectId, email);

        model.addAttribute("categories", ExpenseCategory.values());
        model.addAttribute("statuses", ExpenseStatus.values());
    }

    private String redirectToList(Long projectId) {

        return "redirect:/director/projects/"
                + projectId + "/budget";
    }
}