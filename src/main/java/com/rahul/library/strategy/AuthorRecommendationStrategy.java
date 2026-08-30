package com.rahul.library.strategy;
import com.rahul.library.model.Book;
import com.rahul.library.model.Patron;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
/** Recommends unread works by authors previously borrowed by the patron. */
public final class AuthorRecommendationStrategy implements RecommendationStrategy {
    @Override
    public List<Book> recommend(Patron patron, List<Book> catalog, int limit) {
        Set<String> history = new HashSet<>(patron.borrowingHistory());
        Set<String> borrowedAuthors = new HashSet<>();
        catalog.stream()
                .filter(book -> history.contains(book.isbn()))
                .forEach(book -> borrowedAuthors.add(book.author()));
        return catalog.stream()
                .filter(book -> borrowedAuthors.contains(book.author()) && !history.contains(book.isbn()))
                .limit(limit)
                .toList();
    }
}
