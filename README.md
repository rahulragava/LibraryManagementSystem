# Library Management System

A dependency-free Java implementation of a library system. It manages catalog records, physical copies, patrons, circulation, multi-branch transfers, reservations, availability notifications, and simple recommendations.

## Run

Requires JDK 17 or newer.

```powershell
javac -d out (Get-ChildItem -Recurse src/main/java -Filter *.java).FullName
java -cp out com.rahul.library.Application
```

## Design

- **Encapsulation:** domain objects expose behavior such as `checkOut`, `returnToShelf`, and `recordBorrowing` rather than public mutable state.
- **SOLID:** `LibraryService` coordinates use cases; `BookRepository` is an abstraction, enabling another storage implementation later; `RecommendationStrategy` is open to new recommendation algorithms.
- **Factory pattern:** `BookFactory` centralizes catalog-book construction.
- **Strategy pattern:** `RecommendationStrategy` allows recommendations to be swapped (`AuthorRecommendationStrategy` is included).
- **Observer pattern:** `AvailabilityObserver` receives a notification when a returned book fulfils the next reservation.
- **Logging:** important catalog, checkout, return, and transfer events use `java.util.logging`.

## Class diagram

```mermaid
classDiagram
  class Book { +title +author +isbn +publicationYear }
  class BookCopy { +barcode +branchId +status +checkOut() +returnToShelf() +transferTo() }
  class Patron { +id +borrowingHistory +updateContact() }
  class Loan
  class LibraryService { +search() +checkout() +returnBook() +reserve() +transfer() }
  class BookRepository
  class InMemoryBookRepository
  class RecommendationStrategy
  class AuthorRecommendationStrategy
  class AvailabilityObserver
  class LoggingNotificationService
  Book "1" <-- "many" BookCopy : isbn
  Patron "1" <-- "many" Loan
  BookCopy "1" <-- "0..1" Loan
  LibraryService --> BookRepository
  LibraryService --> Patron
  LibraryService --> BookCopy
  LibraryService --> RecommendationStrategy
  LibraryService --> AvailabilityObserver
  BookRepository <|.. InMemoryBookRepository
  RecommendationStrategy <|.. AuthorRecommendationStrategy
  AvailabilityObserver <|.. LoggingNotificationService
```

## Key operations

- Add, update, remove and search catalog books by title, author, or ISBN.
- Add/update patrons and retain their ISBN borrowing history.
- Check out and return individual copy barcodes; query available copies by branch.
- Transfer available copies between branches.
- Queue reservations for checked-out titles and notify the next patron on return.
- Produce author-based recommendations from a patron's borrowing history.
