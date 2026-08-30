package com.rahul.library;

import com.rahul.library.factory.BookFactory;
import com.rahul.library.model.Book;
import com.rahul.library.model.BookCopy;
import com.rahul.library.model.Patron;
import com.rahul.library.observer.LoggingNotificationService;
import com.rahul.library.repository.InMemoryBookRepository;
import com.rahul.library.repository.PatronRepository;
import com.rahul.library.service.LibraryService;

import java.time.LocalDate;
import java.util.Scanner;

/** Console entry point for interacting with the library management system. */
public final class Application {
    private static final String DEFAULT_BRANCH = "CENTRAL";

    private final LibraryService library = new LibraryService(new InMemoryBookRepository(), new PatronRepository());
    private final BookFactory bookFactory = new BookFactory();
    private final Scanner input = new Scanner(System.in);

    public static void main(String[] args) {
        new Application().run();
    }

    private void run() {
        library.addAvailabilityObserver(new LoggingNotificationService());
        seedExampleData();
        System.out.println("\nWelcome to the Library Management System");

        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("Choose an option: ");
            try {
                switch (choice) {
                    case "1" -> addBook();
                    case "2" -> addPatron();
                    case "3" -> addCopy();
                    case "4" -> searchBooks();
                    case "5" -> checkoutBook();
                    case "6" -> returnBook();
                    case "7" -> showAvailableCopies();
                    case "0" -> running = false;
                    default -> System.out.println("Please enter a number from the menu.");
                }
            } catch (RuntimeException exception) {
                System.out.println("Unable to complete that action: " + exception.getMessage());
            }
        }
        System.out.println("Goodbye.");
    }

    private void printMenu() {
        System.out.println("""

                1. Add book
                2. Register patron
                3. Add book copy
                4. Search books
                5. Check out a copy
                6. Return a copy
                7. Show available copies
                0. Exit
                """);
    }

    private void addBook() {
        Book book = bookFactory.create(prompt("Title: "), prompt("Author: "), prompt("ISBN: "), integer("Publication year: "));
        library.addBook(book);
        System.out.println("Book added.");
    }

    private void addPatron() {
        library.addPatron(new Patron(prompt("Patron ID: "), prompt("Name: "), prompt("Email: ")));
        System.out.println("Patron registered.");
    }

    private void addCopy() {
        String barcode = prompt("Barcode: ");
        String isbn = prompt("ISBN: ");
        String branch = prompt("Branch ID (CENTRAL): ");
        library.addCopy(new BookCopy(barcode, isbn, branch.isBlank() ? DEFAULT_BRANCH : branch));
        System.out.println("Copy added.");
    }

    private String prompt(String label) {
        System.out.print(label);
        return input.nextLine().trim();
    }

    private void searchBooks() {
        var matches = library.search(prompt("Search by title, author, or ISBN: "));
        if (matches.isEmpty()) System.out.println("No books found.");
        else matches.forEach(book -> System.out.printf("%s — %s (%d), ISBN %s%n", book.title(), book.author(), book.publicationYear(), book.isbn()));
    }

    private void checkoutBook() {
        String barcode = prompt("Barcode: ");
        String patronId = prompt("Patron ID: ");
        int days = integer("Loan duration (days): ");
        library.checkout(barcode, patronId, LocalDate.now().plusDays(days));
        System.out.println("Checkout completed.");
    }

    private void returnBook() {
        library.returnBook(prompt("Barcode: "));
        System.out.println("Return completed.");
    }

    private void showAvailableCopies() {
        String isbn = prompt("ISBN: ");
        String branch = prompt("Branch ID (CENTRAL): ");
        if (branch.isBlank()) branch = DEFAULT_BRANCH;
        var copies = library.availableCopies(isbn, branch);
        System.out.println(copies.isEmpty() ? "No available copies." : "Available barcodes: " + copies.stream().map(BookCopy::barcode).toList());
    }

    private int integer(String label) {
        try { return Integer.parseInt(prompt(label)); }
        catch (NumberFormatException exception) { throw new IllegalArgumentException("Please enter a whole number."); }
    }

    private void seedExampleData() {
        Book book = bookFactory.create("Clean Code", "Robert C. Martin", "9780132350884", 2008);
        library.addBook(book);
        library.addCopy(new BookCopy("BC-001", book.isbn(), DEFAULT_BRANCH));
        library.addPatron(new Patron("P-001", "Ada Lovelace", "ada@example.com"));
    }
}
