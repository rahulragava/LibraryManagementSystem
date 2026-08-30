package com.rahul.library.repository;

import com.rahul.library.model.LibraryBranch;

import java.util.List;
import java.util.Optional;

public interface LibraryBranchRepository {
    void save(LibraryBranch branch);
    Optional<LibraryBranch> findById(String id);
    List<LibraryBranch> findAll();
}
