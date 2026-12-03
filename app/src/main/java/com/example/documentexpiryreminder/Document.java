package com.example.documentexpiryreminder;

public class Document {
    private final long id;
    private final String name;
    private final String category;
    private final String issueDate;
    private final String expiryDate;

    public Document(long id, String name, String category, String issueDate, String expiryDate) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getIssueDate() {
        return issueDate;
    }

    public String getExpiryDate() {
        return expiryDate;
    }
}