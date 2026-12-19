package com.sceneflow.enums;

public enum ExpenseCategory {

    CAST("Oyuncu Ücretleri"),
    CREW("Ekip Ücretleri"),
    EQUIPMENT("Ekipman"),
    LOCATION("Çekim Mekânı"),
    TRANSPORTATION("Ulaşım"),
    CATERING("Yemek ve İkram"),
    POST_PRODUCTION("Post Prodüksiyon"),
    OTHER("Diğer");

    private final String label;

    ExpenseCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}