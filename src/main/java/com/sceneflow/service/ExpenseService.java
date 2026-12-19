package com.sceneflow.service;

import com.sceneflow.dto.BudgetSummary;
import com.sceneflow.dto.ExpenseRequest;
import com.sceneflow.entity.Expense;

import java.util.List;

public interface ExpenseService {

    Expense createExpense(
            Long projectId,
            ExpenseRequest request,
            String email);

    List<Expense> getExpenses(
            Long projectId,
            String email);

    Expense getExpenseById(
            Long projectId,
            Long expenseId,
            String email);

    Expense updateExpense(
            Long projectId,
            Long expenseId,
            ExpenseRequest request,
            String email);

    void deleteExpense(
            Long projectId,
            Long expenseId,
            String email);

    BudgetSummary getBudgetSummary(
            Long projectId,
            String email);
}