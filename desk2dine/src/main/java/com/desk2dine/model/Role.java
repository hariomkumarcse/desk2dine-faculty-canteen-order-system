package com.desk2dine.model;

public enum Role {
    FACULTY("Faculty"),
    STAFF("Canteen staff");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
