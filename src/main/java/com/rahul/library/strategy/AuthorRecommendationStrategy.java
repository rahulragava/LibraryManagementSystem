package com.rahul.library.strategy;
import com.rahul.library.model.*;
import java.util.*;
/** Recommends unread works by authors previously borrowed by the patron. */
public final class AuthorRecommendationStrategy implements RecommendationStrategy {
 public List<Book> recommend(Patron p, List<Book> catalog, int limit) {
  Set<String> history = new HashSet<>(p.borrowingHistory()); Set<String> authors = new HashSet<>();
  catalog.stream().filter(b -> history.contains(b.isbn())).forEach(b -> authors.add(b.author()));
  return catalog.stream().filter(b -> authors.contains(b.author()) && !history.contains(b.isbn())).limit(limit).toList();
 }
}
