package com.example.documentexpiryreminder;

public enum Status {
    VALID("Valid"),
    EXPIRING("Expiring Soon"),
    EXPIRED("Expired");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}