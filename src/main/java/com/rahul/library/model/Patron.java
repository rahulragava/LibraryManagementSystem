package com.rahul.library.model;

import java.util.*;

public final class Patron {
    private final String id;
    private String name;
    private String email;
    private final List<String> borrowingHistory = new ArrayList<>();
    public Patron(String id, String name, String email) {
        this.id = required(id);
        this.name = required(name);
        this.email = required(email);
    }

    private static String required(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Patron information is required");
        }
        return value.trim();
    }
    public String id() { return id; }
    public String name() { return name; }
    public String email() { return email; }
    public List<String> borrowingHistory() { return List.copyOf(borrowingHistory); }
    public void updateContact(String name, String email) {
        this.name = required(name);
        this.email = required(email);
    }

    public void recordBorrowing(String isbn) {
        borrowingHistory.add(isbn);
    }
}
