package com.rahul.library;

import com.rahul.library.factory.BookFactory;
import com.rahul.library.model.Book;
import com.rahul.library.model.BookCopy;
import com.rahul.library.model.LibraryBranch;
import com.rahul.library.model.Patron;
import com.rahul.library.observer.LoggingNotificationService;
import com.rahul.library.repository.InMemoryBookRepository;
import com.rahul.library.repository.InMemoryLibraryBranchRepository;
import com.rahul.library.repository.InMemoryPatronRepository;
import com.rahul.library.service.LibraryService;
import com.rahul.library.strategy.AuthorRecommendationStrategy;

import java.time.LocalDate;
import java.util.Scanner;

/** Interactive console entry point for the Library Management System. */
public final class Application {
    private static final String DEFAULT_BRANCH = "CENTRAL";

    private final LibraryService library = new LibraryService(
            new InMemoryBookRepository(), new InMemoryPatronRepository(), new InMemoryLibraryBranchRepository());
    private final BookFactory bookFactory = new BookFactory();
    private final Scanner input = new Scanner(System.in);

    public static void main(String[] args) { new Application().run(); }

    private void run() {
        library.addAvailabilityObserver(new LoggingNotificationService());
        seedExampleData();
        System.out.println("\nWelcome to the Library Management System");
        boolean running = true;
        while (running) {
            printMenu();
            try {
                running = execute(prompt("Choose an option: "));
            } catch (RuntimeException exception) {
                System.out.println("Unable to complete that action: " + exception.getMessage());
            }
        }
        System.out.println("Goodbye.");
    }

    private boolean execute(String choice) {
        switch (choice) {
            case "1" -> addBook();
            case "2" -> updateBook();
            case "3" -> removeBook();
            case "4" -> searchBooks();
            case "5" -> addPatron();
            case "6" -> updatePatron();
            case "7" -> showBorrowingHistory();
            case "8" -> addBranch();
            case "9" -> addCopy();
            case "10" -> removeCopy();
            case "11" -> checkoutBook();
            case "12" -> returnBook();
            case "13" -> showBranchInventory();
            case "14" -> transferCopy();
            case "15" -> reserveBook();
            case "16" -> cancelReservation();
            case "17" -> recommendations();
            case "0" -> { return false; }
            default -> System.out.println("Please enter a number from the menu.");
        }
        return true;
    }

    private void printMenu() {
        System.out.println("""

                CATALOG
                 1. Add book                 2. Update book
                 3. Remove book              4. Search books
                PATRONS
                 5. Register patron          6. Update patron
                 7. View borrowing history
                INVENTORY AND LENDING
                 8. Add branch               9. Add book copy
                10. Remove book copy        11. Check out a copy
                12. Return a copy           13. View branch inventory
                14. Transfer a copy
                RESERVATIONS AND RECOMMENDATIONS
                15. Reserve a book          16. Cancel reservation
                17. View recommendations
                 0. Exit
                """);
    }

    private void addBook() { library.addBook(readBook()); System.out.println("Book added."); }
    private void updateBook() { library.updateBook(readBook()); System.out.println("Book updated."); }
    private Book readBook() { return bookFactory.create(prompt("Title: "), prompt("Author: "), prompt("ISBN: "), integer("Publication year: ")); }
    private void removeBook() { library.removeBook(prompt("ISBN: ")); System.out.println("Book removed."); }

    private void searchBooks() {
        var matches = library.search(prompt("Search by title, author, or ISBN: "));
        if (matches.isEmpty()) System.out.println("No books found.");
        else matches.forEach(book -> System.out.printf("%s - %s (%d), ISBN %s%n", book.title(), book.author(), book.publicationYear(), book.isbn()));
    }

    private void addPatron() { library.addPatron(new Patron(prompt("Patron ID: "), prompt("Name: "), prompt("Email: "))); System.out.println("Patron registered."); }
    private void updatePatron() { library.updatePatron(prompt("Patron ID: "), prompt("Name: "), prompt("Email: ")); System.out.println("Patron updated."); }
    private void showBorrowingHistory() {
        Patron patron = library.findPatron(prompt("Patron ID: ")).orElseThrow(() -> new IllegalArgumentException("Unknown patron"));
        System.out.println(patron.borrowingHistory().isEmpty() ? "No borrowing history." : "Borrowed ISBNs: " + patron.borrowingHistory());
    }

    private void addBranch() { library.addBranch(new LibraryBranch(prompt("Branch ID: "), prompt("Branch name: "), prompt("Address: "))); System.out.println("Branch added."); }
    private void addCopy() {
        library.addCopy(new BookCopy(prompt("Barcode: "), prompt("ISBN: "), defaultBranch(prompt("Branch ID (CENTRAL): "))));
        System.out.println("Copy added.");
    }
    private void removeCopy() { library.removeCopy(prompt("Barcode: ")); System.out.println("Copy removed."); }

    private void checkoutBook() {
        library.checkout(prompt("Barcode: "), prompt("Patron ID: "), LocalDate.now().plusDays(integer("Loan duration (days): ")));
        System.out.println("Checkout completed.");
    }
    private void returnBook() { library.returnBook(prompt("Barcode: ")); System.out.println("Return completed."); }
    private void showBranchInventory() {
        var copies = library.copiesForBranch(defaultBranch(prompt("Branch ID (CENTRAL): ")));
        if (copies.isEmpty()) System.out.println("No copies at this branch.");
        else copies.forEach(copy -> System.out.printf("%s | ISBN %s | %s%s%n", copy.barcode(), copy.isbn(), copy.status(), copy.reservedForPatronId() == null ? "" : " for " + copy.reservedForPatronId()));
    }
    private void transferCopy() { library.transfer(prompt("Barcode: "), prompt("Destination branch ID: ")); System.out.println("Transfer completed."); }

    private void reserveBook() { library.reserve(prompt("ISBN: "), prompt("Patron ID: ")); System.out.println("Reservation queued."); }
    private void cancelReservation() { library.cancelReservation(prompt("ISBN: "), prompt("Patron ID: ")); System.out.println("Reservation cancelled."); }
    private void recommendations() {
        var books = library.recommendationsFor(prompt("Patron ID: "), new AuthorRecommendationStrategy(), 5);
        if (books.isEmpty()) System.out.println("No recommendations yet. Borrow books by an author with more catalogue titles.");
        else books.forEach(book -> System.out.printf("%s by %s%n", book.title(), book.author()));
    }

    private String prompt(String label) { System.out.print(label); return input.nextLine().trim(); }
    private int integer(String label) {
        try { return Integer.parseInt(prompt(label)); }
        catch (NumberFormatException exception) { throw new IllegalArgumentException("Please enter a whole number."); }
    }
    private String defaultBranch(String branch) { return branch.isBlank() ? DEFAULT_BRANCH : branch; }

    private void seedExampleData() {
        library.addBranch(new LibraryBranch(DEFAULT_BRANCH, "Central Library", "1 Library Street"));
        Book book = bookFactory.create("Clean Code", "Robert C. Martin", "9780132350884", 2008);
        library.addBook(book);
        library.addCopy(new BookCopy("BC-001", book.isbn(), DEFAULT_BRANCH));
        library.addPatron(new Patron("P-001", "Ada Lovelace", "ada@example.com"));
    }
}
