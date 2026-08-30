package com.rahul.library.service;

import com.rahul.library.model.Book;
import com.rahul.library.model.BookCopy;
import com.rahul.library.model.CopyStatus;
import com.rahul.library.model.LibraryBranch;
import com.rahul.library.model.Patron;
import com.rahul.library.repository.InMemoryBookRepository;
import com.rahul.library.repository.InMemoryLibraryBranchRepository;
import com.rahul.library.repository.InMemoryPatronRepository;
import com.rahul.library.strategy.AuthorRecommendationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryServiceTest {
    private static final String ISBN = "978-0-01";
    private LibraryService library;

    @BeforeEach
    void setUp() {
        library = new LibraryService(new InMemoryBookRepository(), new InMemoryPatronRepository(), new InMemoryLibraryBranchRepository());
        library.addBranch(new LibraryBranch("CENTRAL", "Central", "1 Main Street"));
        library.addBranch(new LibraryBranch("NORTH", "North", "2 North Street"));
        library.addBook(new Book("Domain-Driven Design", "Eric Evans", ISBN, 2003));
        library.addBook(new Book("DDD Distilled", "Vaughn Vernon", "978-0-02", 2016));
        library.addBook(new Book("Another DDD Book", "Eric Evans", "978-0-03", 2005));
        library.addPatron(new Patron("P1", "Ada", "ada@example.com"));
        library.addPatron(new Patron("P2", "Grace", "grace@example.com"));
        library.addCopy(new BookCopy("COPY-1", ISBN, "CENTRAL"));
    }

    @Test
    void searchesBooksByTitleAuthorAndIsbn() {
        assertEquals(1, library.search("domain-driven").size());
        assertEquals(2, library.search("eric evans").size());
        assertEquals(1, library.search(ISBN).size());
    }

    @Test
    void updatesAnExistingBook() {
        library.updateBook(new Book("Updated Domain-Driven Design", "Eric Evans", ISBN, 2004));

        Book updated = library.search(ISBN).get(0);
        assertEquals("Updated Domain-Driven Design", updated.title());
        assertEquals(2004, updated.publicationYear());
    }

    @Test
    void returnedCopyIsHeldForFirstPatronInReservationQueue() {
        AtomicReference<String> notifiedPatron = new AtomicReference<>();
        library.addAvailabilityObserver((book, patronId) -> notifiedPatron.set(patronId));
        library.checkout("COPY-1", "P1", LocalDate.now().plusDays(14));
        library.reserve(ISBN, "P2");

        library.returnBook("COPY-1");

        BookCopy heldCopy = library.copiesForBranch("CENTRAL").get(0);
        assertEquals(CopyStatus.RESERVED, heldCopy.status());
        assertEquals("P2", heldCopy.reservedForPatronId());
        assertEquals("P2", notifiedPatron.get());
        assertThrows(IllegalStateException.class, () -> library.checkout("COPY-1", "P1", LocalDate.now().plusDays(14)));
        assertTrue(library.activeLoan("COPY-1").isEmpty());

        library.checkout("COPY-1", "P2", LocalDate.now().plusDays(14));
        assertEquals("P2", library.activeLoan("COPY-1").orElseThrow().patronId());
    }

    @Test
    void cannotReserveBookWhenAnAvailableCopyExists() {
        assertThrows(IllegalStateException.class, () -> library.reserve(ISBN, "P2"));
    }

    @Test
    void transferRequiresKnownBranchAndAvailableCopy() {
        library.transfer("COPY-1", "NORTH");
        assertEquals("NORTH", library.copiesForBranch("NORTH").get(0).branchId());

        assertThrows(java.util.NoSuchElementException.class, () -> library.transfer("COPY-1", "UNKNOWN"));
        library.checkout("COPY-1", "P1", LocalDate.now().plusDays(14));
        assertThrows(IllegalStateException.class, () -> library.transfer("COPY-1", "CENTRAL"));
    }

    @Test
    void bookCanBeRemovedAfterItsAvailableCopyIsRemoved() {
        assertThrows(IllegalStateException.class, () -> library.removeBook(ISBN));
        library.removeCopy("COPY-1");
        library.removeBook(ISBN);
        assertFalse(library.search(ISBN).stream().anyMatch(book -> book.isbn().equals(ISBN)));
    }

    @Test
    void patronUpdateHistoryAndRecommendationsWork() {
        library.updatePatron("P1", "Ada Lovelace", "ada.lovelace@example.com");
        library.checkout("COPY-1", "P1", LocalDate.now().plusDays(7));
        library.returnBook("COPY-1");

        Patron patron = library.findPatron("P1").orElseThrow();
        assertEquals("Ada Lovelace", patron.name());
        assertEquals(1, patron.borrowingHistory().size());
        assertEquals("978-0-03", library.recommendationsFor("P1", new AuthorRecommendationStrategy(), 5).get(0).isbn());
    }
}
