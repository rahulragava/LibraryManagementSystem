# Library Management System

A Java 17 console application for managing books, physical copies, patrons, loans, branch inventory, reservations, and recommendations. Data is deliberately held in memory; persistence is out of scope.

## Run and test

Use JDK 17+ and Maven 3.9+.

```powershell
mvn test
mvn exec:java -Dexec.mainClass=com.rahul.library.Application
```

Alternatively, run `Application` directly from IntelliJ IDEA. The menu remains open until you select `0`.

The application seeds a `CENTRAL` branch, book `9780132350884`, copy `BC-001`, and patron `P-001` for an immediate checkout/return demonstration.

## Features

- Add, update, remove, and search books by title, author, or ISBN.
- Add and update patrons; retain an immutable view of their borrowing history.
- Register and remove physical copies, with `AVAILABLE`, `RESERVED`, and `BORROWED` inventory states.
- Check out and return copies with future due-date validation.
- Add branches, view their inventory, and transfer only available copies to a known branch.
- Reserve checked-out books in FIFO order. On return, the copy is held for and the next patron is notified; other patrons cannot check it out.
- Recommend unread books by authors a patron has borrowed previously.

## Design choices

- **Encapsulation:** entities retain state privately and expose domain behaviour (`BookCopy.checkOut`, `reserveFor`, `transferTo`, and `Patron.updateContact`).
- **Abstraction / dependency inversion:** `LibraryService` depends on `BookRepository`, `PatronRepository`, and `LibraryBranchRepository` interfaces; in-memory implementations are injected at application startup.
- **Factory pattern:** `BookFactory` centralizes `Book` construction and validation.
- **Strategy pattern:** `RecommendationStrategy` makes the recommendation algorithm replaceable. `AuthorRecommendationStrategy` is the supplied implementation.
- **Observer pattern:** `AvailabilityObserver` decouples reservation availability from notifications. `LoggingNotificationService` is the supplied observer.
- **Logging:** `java.util.logging` records important catalogue and circulation events.
- **Collections:** `Map` provides fast lookup for books, patrons, copies, and active loans; `Deque` implements a FIFO reservation queue; `List` exposes query results safely.

## Class diagram

```mermaid
classDiagram
    class Book {
        +title: String
        +author: String
        +isbn: String
        +publicationYear: int
    }
    class BookCopy {
        +barcode: String
        +branchId: String
        +status: CopyStatus
        +reservedForPatronId: String
        +reserveFor(patronId)
        +checkOut(patronId)
        +returnToShelf()
        +transferTo(branchId)
    }
    class Patron {
        +id: String
        +borrowingHistory: List~String~
        +updateContact(name, email)
    }
    class LibraryBranch
    class Loan
    class LibraryService
    class BookRepository
    class PatronRepository
    class LibraryBranchRepository
    class InMemoryBookRepository
    class InMemoryPatronRepository
    class InMemoryLibraryBranchRepository
    class BookFactory
    class RecommendationStrategy
    class AuthorRecommendationStrategy
    class AvailabilityObserver
    class LoggingNotificationService

    Book "1" <-- "many" BookCopy : ISBN
    Patron "1" <-- "many" Loan
    BookCopy "1" <-- "0..1" Loan
    LibraryBranch "1" <-- "many" BookCopy
    LibraryService --> BookRepository
    LibraryService --> PatronRepository
    LibraryService --> LibraryBranchRepository
    LibraryService --> AvailabilityObserver
    LibraryService --> RecommendationStrategy
    BookRepository <|.. InMemoryBookRepository
    PatronRepository <|.. InMemoryPatronRepository
    LibraryBranchRepository <|.. InMemoryLibraryBranchRepository
    RecommendationStrategy <|.. AuthorRecommendationStrategy
    AvailabilityObserver <|.. LoggingNotificationService
    BookFactory --> Book
```

## Tests

`LibraryServiceTest` covers search, reservation fulfilment and protected checkout, branch transfer rules, copy/book removal rules, patron updates, borrowing history, and recommendations.
