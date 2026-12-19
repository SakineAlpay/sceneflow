package com.sceneflow.dto;

import java.math.BigDecimal;

public record BudgetSummary(
        BigDecimal totalBudget,
        BigDecimal paidAmount,
        BigDecimal pendingAmount,
        BigDecimal remainingBudget,
        BigDecimal availableBudget,
        boolean overBudget
) {
}