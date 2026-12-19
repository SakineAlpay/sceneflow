package com.sceneflow.enums;

public enum ExpenseStatus {

    PENDING("Ödeme Bekliyor"),
    PAID("Ödendi"),
    CANCELLED("İptal Edildi");

    private final String label;

    ExpenseStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}