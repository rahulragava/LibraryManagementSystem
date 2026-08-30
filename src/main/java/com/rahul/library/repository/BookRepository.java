package com.rahul.library.repository;
import com.rahul.library.model.Book;
import java.util.*;
public interface BookRepository { void save(Book book); Optional<Book> findByIsbn(String isbn); List<Book> findAll(); void delete(String isbn); }
