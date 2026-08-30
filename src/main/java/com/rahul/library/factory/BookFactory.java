package com.rahul.library.factory;
import com.rahul.library.model.Book;
/** Factory centralizes creation/validation when additional book formats are added. */
public final class BookFactory {
    public Book create(String title, String author, String isbn, int year) {
        return new Book(title, author, isbn, year);
    }
}
