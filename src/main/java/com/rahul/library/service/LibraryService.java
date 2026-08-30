package com.rahul.library.service;

import com.rahul.library.model.Book;
import com.rahul.library.model.BookCopy;
import com.rahul.library.model.CopyStatus;
import com.rahul.library.model.LibraryBranch;
import com.rahul.library.model.Loan;
import com.rahul.library.model.Patron;
import com.rahul.library.observer.AvailabilityObserver;
import com.rahul.library.repository.BookRepository;
import com.rahul.library.repository.LibraryBranchRepository;
import com.rahul.library.repository.PatronRepository;
import com.rahul.library.strategy.RecommendationStrategy;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.logging.Logger;

/** Application service that owns the business rules for catalogue and lending operations. */
public final class LibraryService {
    private static final Logger LOG = Logger.getLogger(LibraryService.class.getName());

    private final BookRepository books;
    private final PatronRepository patrons;
    private final LibraryBranchRepository branches;
    private final Map<String, BookCopy> copies = new HashMap<>();
    private final Map<String, Loan> loansByBarcode = new HashMap<>();
    private final Map<String, Deque<String>> reservationsByIsbn = new HashMap<>();
    private final List<AvailabilityObserver> observers = new ArrayList<>();

    public LibraryService(BookRepository books, PatronRepository patrons, LibraryBranchRepository branches) {
        this.books = books;
        this.patrons = patrons;
        this.branches = branches;
    }

    public void addBook(Book book) {
        if (books.findByIsbn(book.isbn()).isPresent()) throw new IllegalArgumentException("A book with this ISBN already exists");
        books.save(book);
        LOG.info(() -> "Added catalog book " + book.isbn());
    }

    public void updateBook(Book book) {
        requireBook(book.isbn());
        books.save(book);
        LOG.info(() -> "Updated catalog book " + book.isbn());
    }

    public void removeBook(String isbn) {
        requireBook(isbn);
        if (copies.values().stream().anyMatch(copy -> copy.isbn().equals(isbn))) {
            throw new IllegalStateException("Remove all copies before removing this book");
        }
        books.delete(isbn);
        reservationsByIsbn.remove(isbn);
        LOG.info(() -> "Removed catalog book " + isbn);
    }

    public List<Book> search(String text) {
        String query = text == null ? "" : text.toLowerCase(Locale.ROOT).trim();
        return books.findAll().stream()
                .filter(book -> book.title().toLowerCase(Locale.ROOT).contains(query)
                        || book.author().toLowerCase(Locale.ROOT).contains(query)
                        || book.isbn().contains(query))
                .toList();
    }

    public void addPatron(Patron patron) {
        if (patrons.findById(patron.id()).isPresent()) throw new IllegalArgumentException("A patron with this ID already exists");
        patrons.save(patron);
    }

    public void updatePatron(String id, String name, String email) {
        requirePatron(id).updateContact(name, email);
        LOG.info(() -> "Updated patron " + id);
    }

    public Optional<Patron> findPatron(String id) { return patrons.findById(id); }

    public void addBranch(LibraryBranch branch) {
        if (branches.findById(branch.id()).isPresent()) throw new IllegalArgumentException("A branch with this ID already exists");
        branches.save(branch);
    }

    public List<LibraryBranch> branches() { return branches.findAll(); }

    public void addCopy(BookCopy copy) {
        requireBook(copy.isbn());
        requireBranch(copy.branchId());
        if (copies.putIfAbsent(copy.barcode(), copy) != null) throw new IllegalArgumentException("Duplicate barcode");
    }

    public void removeCopy(String barcode) {
        BookCopy copy = requireCopy(barcode);
        if (copy.status() != CopyStatus.AVAILABLE) throw new IllegalStateException("Only available copies can be removed");
        copies.remove(barcode);
        LOG.info(() -> "Removed copy " + barcode);
    }

    public List<BookCopy> availableCopies(String isbn, String branchId) {
        requireBook(isbn);
        requireBranch(branchId);
        return copies.values().stream()
                .filter(copy -> copy.isbn().equals(isbn) && copy.branchId().equals(branchId) && copy.status() == CopyStatus.AVAILABLE)
                .toList();
    }

    public List<BookCopy> copiesForBranch(String branchId) {
        requireBranch(branchId);
        return copies.values().stream().filter(copy -> copy.branchId().equals(branchId)).toList();
    }

    public Loan checkout(String barcode, String patronId, LocalDate dueDate) {
        if (dueDate == null || !dueDate.isAfter(LocalDate.now())) throw new IllegalArgumentException("Due date must be in the future");
        Patron patron = requirePatron(patronId);
        BookCopy copy = requireCopy(barcode);
        copy.checkOut(patronId);
        Loan loan = new Loan(barcode, patronId, LocalDate.now(), dueDate);
        loansByBarcode.put(barcode, loan);
        patron.recordBorrowing(copy.isbn());
        LOG.info(() -> "Checked out " + barcode + " to " + patronId);
        return loan;
    }

    public void returnBook(String barcode) {
        BookCopy copy = requireCopy(barcode);
        if (loansByBarcode.remove(barcode) == null) throw new IllegalStateException("Copy is not on loan");
        copy.returnToShelf();
        LOG.info(() -> "Returned " + barcode);
        fulfilNextReservation(copy);
    }

    public void transfer(String barcode, String destinationBranchId) {
        requireBranch(destinationBranchId);
        BookCopy copy = requireCopy(barcode);
        copy.transferTo(destinationBranchId);
        LOG.info(() -> "Transferred " + barcode + " to " + destinationBranchId);
    }

    public void reserve(String isbn, String patronId) {
        requireBook(isbn);
        requirePatron(patronId);
        if (hasAvailableCopy(isbn)) throw new IllegalStateException("A copy is already available; check it out instead");
        if (isAlreadyQueuedOrHolding(isbn, patronId)) throw new IllegalStateException("Patron already has a reservation for this book");
        reservationsByIsbn.computeIfAbsent(isbn, ignored -> new ArrayDeque<>()).addLast(patronId);
        LOG.info(() -> "Reserved " + isbn + " for " + patronId);
    }

    public void cancelReservation(String isbn, String patronId) {
        Deque<String> queue = reservationsByIsbn.get(isbn);
        if (queue != null && queue.remove(patronId)) return;
        copies.values().stream()
                .filter(copy -> copy.isbn().equals(isbn) && copy.status() == CopyStatus.RESERVED && patronId.equals(copy.reservedForPatronId()))
                .findFirst()
                .ifPresentOrElse(copy -> {
                    copy.cancelReservation();
                    fulfilNextReservation(copy);
                }, () -> { throw new NoSuchElementException("No reservation found"); });
    }

    public int reservationCount(String isbn) {
        return reservationsByIsbn.getOrDefault(isbn, new ArrayDeque<>()).size();
    }

    public void addAvailabilityObserver(AvailabilityObserver observer) { observers.add(observer); }

    public List<Book> recommendationsFor(String patronId, RecommendationStrategy strategy, int limit) {
        if (limit <= 0) throw new IllegalArgumentException("Limit must be positive");
        return strategy.recommend(requirePatron(patronId), books.findAll(), limit);
    }

    public Optional<Loan> activeLoan(String barcode) { return Optional.ofNullable(loansByBarcode.get(barcode)); }

    private void fulfilNextReservation(BookCopy copy) {
        Deque<String> queue = reservationsByIsbn.get(copy.isbn());
        if (queue == null || queue.isEmpty()) return;
        String patronId = queue.removeFirst();
        copy.reserveFor(patronId);
        Book book = requireBook(copy.isbn());
        observers.forEach(observer -> observer.bookAvailable(book, patronId));
    }

    private boolean hasAvailableCopy(String isbn) {
        return copies.values().stream().anyMatch(copy -> copy.isbn().equals(isbn) && copy.status() == CopyStatus.AVAILABLE);
    }

    private boolean isAlreadyQueuedOrHolding(String isbn, String patronId) {
        boolean queued = reservationsByIsbn.getOrDefault(isbn, new ArrayDeque<>()).contains(patronId);
        boolean holding = copies.values().stream().anyMatch(copy -> copy.isbn().equals(isbn)
                && copy.status() == CopyStatus.RESERVED && patronId.equals(copy.reservedForPatronId()));
        return queued || holding;
    }

    private Book requireBook(String isbn) { return books.findByIsbn(isbn).orElseThrow(() -> new NoSuchElementException("Unknown ISBN: " + isbn)); }
    private Patron requirePatron(String id) { return patrons.findById(id).orElseThrow(() -> new NoSuchElementException("Unknown patron: " + id)); }
    private LibraryBranch requireBranch(String id) { return branches.findById(id).orElseThrow(() -> new NoSuchElementException("Unknown branch: " + id)); }
    private BookCopy requireCopy(String barcode) { BookCopy copy = copies.get(barcode); if (copy == null) throw new NoSuchElementException("Unknown barcode: " + barcode); return copy; }
}
