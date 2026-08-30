package com.rahul.library.model;
import java.time.LocalDate;
public record Loan(String barcode, String patronId, LocalDate checkoutDate, LocalDate dueDate) { }
