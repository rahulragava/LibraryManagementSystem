package com.rahul.library;
import com.rahul.library.factory.BookFactory;
import com.rahul.library.model.*;
import com.rahul.library.observer.LoggingNotificationService;
import com.rahul.library.repository.*;
import com.rahul.library.service.LibraryService;
import com.rahul.library.strategy.AuthorRecommendationStrategy;
import java.time.LocalDate;
/** Minimal executable demonstration. */
public final class Application {
 public static void main(String[] args) {
  LibraryService library = new LibraryService(new InMemoryBookRepository(), new PatronRepository());
  BookFactory factory = new BookFactory(); Book book = factory.create("Clean Code", "Robert C. Martin", "9780132350884", 2008);
  library.addBook(book); library.addCopy(new BookCopy("BC-001", book.isbn(), "CENTRAL")); library.addPatron(new Patron("P-001", "Ada Lovelace", "ada@example.com"));
  library.addAvailabilityObserver(new LoggingNotificationService()); library.checkout("BC-001", "P-001", LocalDate.now().plusWeeks(2)); library.returnBook("BC-001");
  System.out.println("Available copies: " + library.availableCopies(book.isbn(), "CENTRAL").size());
  System.out.println("Recommendations: " + library.recommendationsFor("P-001", new AuthorRecommendationStrategy(), 5));
 }
}
