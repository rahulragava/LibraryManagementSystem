package com.rahul.library.repository;
import com.rahul.library.model.Patron;
import java.util.*;
public final class PatronRepository { private final Map<String, Patron> patrons = new HashMap<>(); public void save(Patron p) { patrons.put(p.id(),p); } public Optional<Patron> findById(String id) { return Optional.ofNullable(patrons.get(id)); } public List<Patron> findAll() { return List.copyOf(patrons.values()); } }
