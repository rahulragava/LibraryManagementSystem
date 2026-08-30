package com.rahul.library.observer;
import com.rahul.library.model.Book;
public interface AvailabilityObserver { void bookAvailable(Book book, String patronId); }
