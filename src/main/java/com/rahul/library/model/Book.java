package com.rahul.library.model;

import java.util.Objects;

/** Immutable bibliographic record; ISBN is the identity of a title. */
public final class Book {
    private final String title;
    private final String author;
    private final String isbn;
    private final int publicationYear;

    public Book(String title, String author, String isbn, int publicationYear) {
        this.title = required(title, "title");
        this.author = required(author, "author");
        this.isbn = required(isbn, "isbn");
        if (publicationYear < 0) {
            throw new IllegalArgumentException("publication year must be positive");
        }
        this.publicationYear = publicationYear;
    }
    private static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }
    public String title() { return title; }
    public String author() { return author; }
    public String isbn() { return isbn; }
    public int publicationYear() { return publicationYear; }

    @Override
    public boolean equals(Object other) {
        return other instanceof Book book && isbn.equals(book.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }
}
