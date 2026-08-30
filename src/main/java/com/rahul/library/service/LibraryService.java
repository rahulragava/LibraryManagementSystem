package com.rahul.library.service;

import com.rahul.library.model.*;
import com.rahul.library.observer.AvailabilityObserver;
import com.rahul.library.repository.*;
import com.rahul.library.strategy.RecommendationStrategy;
import java.time.LocalDate;
import java.util.*;
import java.util.logging.Logger;

/** Application service coordinating catalog, members, circulation and reservations. */
public final class LibraryService {
    private static final Logger LOG = Logger.getLogger(LibraryService.class.getName());
    private final BookRepository books;
    private final PatronRepository patrons;
    private final Map<String, BookCopy> copies = new HashMap<>();
    private final Map<String, Loan> loansByBarcode = new HashMap<>();
    private final Map<String, Deque<String>> reservationsByIsbn = new HashMap<>();
    private final List<AvailabilityObserver> observers = new ArrayList<>();

    public LibraryService(BookRepository books, PatronRepository patrons) { this.books = books; this.patrons = patrons; }
    public void addBook(Book book) { books.save(book); LOG.info(() -> "Added catalog book " + book.isbn()); }
    public void updateBook(Book book) { requireBook(book.isbn()); books.save(book); }
    public void removeBook(String isbn) { if (copies.values().stream().anyMatch(c -> c.isbn().equals(isbn))) throw new IllegalStateException("Remove copies before removing a book"); books.delete(isbn); }
    public List<Book> search(String text) { String q = text.toLowerCase(Locale.ROOT); return books.findAll().stream().filter(b -> b.title().toLowerCase(Locale.ROOT).contains(q) || b.author().toLowerCase(Locale.ROOT).contains(q) || b.isbn().contains(q)).toList(); }
    public void addPatron(Patron patron) { patrons.save(patron); }
    public void addCopy(BookCopy copy) { requireBook(copy.isbn()); if (copies.putIfAbsent(copy.barcode(), copy) != null) throw new IllegalArgumentException("Duplicate barcode"); }
    public List<BookCopy> availableCopies(String isbn, String branchId) { return copies.values().stream().filter(c -> c.isbn().equals(isbn) && c.branchId().equals(branchId) && c.status() == CopyStatus.AVAILABLE).toList(); }
    public Loan checkout(String barcode, String patronId, LocalDate dueDate) {
        Patron patron = requirePatron(patronId); BookCopy copy = requireCopy(barcode); copy.checkOut();
        Loan loan = new Loan(barcode, patronId, LocalDate.now(), dueDate); loansByBarcode.put(barcode, loan); patron.recordBorrowing(copy.isbn());
        LOG.info(() -> "Checked out " + barcode + " to " + patronId); return loan;
    }
    public void returnBook(String barcode) {
        BookCopy copy = requireCopy(barcode); if (loansByBarcode.remove(barcode) == null) throw new IllegalStateException("Copy is not on loan");
        copy.returnToShelf(); LOG.info(() -> "Returned " + barcode); notifyNextReservation(copy.isbn());
    }
    public void transfer(String barcode, String destinationBranchId) { requireCopy(barcode).transferTo(destinationBranchId); LOG.info(() -> "Transferred " + barcode + " to " + destinationBranchId); }
    public void reserve(String isbn, String patronId) { requireBook(isbn); requirePatron(patronId); Deque<String> queue = reservationsByIsbn.computeIfAbsent(isbn, k -> new ArrayDeque<>()); if (!queue.contains(patronId)) queue.addLast(patronId); }
    public void addAvailabilityObserver(AvailabilityObserver observer) { observers.add(observer); }
    public List<Book> recommendationsFor(String patronId, RecommendationStrategy strategy, int limit) { return strategy.recommend(requirePatron(patronId), books.findAll(), limit); }
    public Optional<Loan> activeLoan(String barcode) { return Optional.ofNullable(loansByBarcode.get(barcode)); }
    private void notifyNextReservation(String isbn) { Deque<String> q = reservationsByIsbn.get(isbn); if (q == null || q.isEmpty()) return; String patronId = q.removeFirst(); Book b = requireBook(isbn); observers.forEach(o -> o.bookAvailable(b, patronId)); }
    private Book requireBook(String isbn) { return books.findByIsbn(isbn).orElseThrow(() -> new NoSuchElementException("Unknown ISBN: " + isbn)); }
    private Patron requirePatron(String id) { return patrons.findById(id).orElseThrow(() -> new NoSuchElementException("Unknown patron: " + id)); }
    private BookCopy requireCopy(String barcode) { BookCopy c = copies.get(barcode); if (c == null) throw new NoSuchElementException("Unknown barcode: " + barcode); return c; }
}
