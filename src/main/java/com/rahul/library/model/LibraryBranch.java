package com.rahul.library.model;

public record LibraryBranch(String id, String name, String address) {
    public LibraryBranch {
        if (id == null || id.isBlank() || name == null || name.isBlank() || address == null || address.isBlank()) {
            throw new IllegalArgumentException("Branch id, name and address are required");
        }
    }
}
