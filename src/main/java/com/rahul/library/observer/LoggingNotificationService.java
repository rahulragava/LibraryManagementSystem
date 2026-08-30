package com.rahul.library.observer;
import com.rahul.library.model.Book;
import java.util.logging.Logger;
public final class LoggingNotificationService implements AvailabilityObserver { private static final Logger LOG = Logger.getLogger(LoggingNotificationService.class.getName()); public void bookAvailable(Book b, String patronId) { LOG.info(() -> "Notified patron " + patronId + ": " + b.title() + " is available"); } }
