package com.rahul.library.repository;
import com.rahul.library.model.Book;
import java.util.*;
public final class InMemoryBookRepository implements BookRepository {
 private final Map<String, Book> books = new HashMap<>();
 public void save(Book b) { books.put(b.isbn(), b); } public Optional<Book> findByIsbn(String isbn) { return Optional.ofNullable(books.get(isbn)); }
 public List<Book> findAll() { return List.copyOf(books.values()); } public void delete(String isbn) { books.remove(isbn); }
}
