package com.rahul.library.strategy;
import com.rahul.library.model.Book;
import com.rahul.library.model.Patron;
import java.util.List;

public interface RecommendationStrategy {
    List<Book> recommend(Patron patron, List<Book> catalog, int limit);
}
