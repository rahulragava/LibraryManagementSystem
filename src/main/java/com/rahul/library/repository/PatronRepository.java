package com.rahul.library.repository;

import com.rahul.library.model.Patron;

import java.util.List;
import java.util.Optional;

public interface PatronRepository {
    void save(Patron patron);
    Optional<Patron> findById(String id);
    List<Patron> findAll();
}
