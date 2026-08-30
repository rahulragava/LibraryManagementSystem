package com.rahul.library.strategy;
import com.rahul.library.model.*;
import java.util.List;
public interface RecommendationStrategy { List<Book> recommend(Patron patron, List<Book> catalog, int limit); }
