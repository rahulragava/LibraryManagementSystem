package com.rahul.library.repository;

import com.rahul.library.model.Patron;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryPatronRepository implements PatronRepository {
    private final Map<String, Patron> patrons = new HashMap<>();

    @Override public void save(Patron patron) { patrons.put(patron.id(), patron); }
    @Override public Optional<Patron> findById(String id) { return Optional.ofNullable(patrons.get(id)); }
    @Override public List<Patron> findAll() { return List.copyOf(patrons.values()); }
}
