package com.rahul.library.repository;

import com.rahul.library.model.LibraryBranch;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryLibraryBranchRepository implements LibraryBranchRepository {
    private final Map<String, LibraryBranch> branches = new HashMap<>();

    @Override public void save(LibraryBranch branch) { branches.put(branch.id(), branch); }
    @Override public Optional<LibraryBranch> findById(String id) { return Optional.ofNullable(branches.get(id)); }
    @Override public List<LibraryBranch> findAll() { return List.copyOf(branches.values()); }
}
