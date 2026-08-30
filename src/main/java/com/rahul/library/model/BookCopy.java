package com.rahul.library.model;

/** A lendable physical copy, independently tracked across branches. */
public final class BookCopy {
    private final String barcode;
    private final String isbn;
    private String branchId;
    private CopyStatus status = CopyStatus.AVAILABLE;

    public BookCopy(String barcode, String isbn, String branchId) {
        if (barcode == null || barcode.isBlank() || isbn == null || isbn.isBlank() || branchId == null || branchId.isBlank())
            throw new IllegalArgumentException("barcode, isbn and branch are required");
        this.barcode = barcode; this.isbn = isbn; this.branchId = branchId;
    }
    public String barcode() { return barcode; }
    public String isbn() { return isbn; }
    public String branchId() { return branchId; }
    public CopyStatus status() { return status; }
    public void checkOut() { require(CopyStatus.AVAILABLE); status = CopyStatus.BORROWED; }
    public void returnToShelf() { require(CopyStatus.BORROWED); status = CopyStatus.AVAILABLE; }
    public void transferTo(String destinationBranchId) { require(CopyStatus.AVAILABLE); branchId = destinationBranchId; }
    private void require(CopyStatus expected) { if (status != expected) throw new IllegalStateException("Copy " + barcode + " is " + status); }
}
