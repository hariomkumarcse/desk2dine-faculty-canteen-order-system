package com.desk2dine.model;

public enum PaymentMethod {
    CASH("Cash", "bi-cash-coin"),
    UPI("UPI", "bi-phone"),
    CARD("Card", "bi-credit-card");

    private final String label;
    private final String icon;

    PaymentMethod(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }
}
