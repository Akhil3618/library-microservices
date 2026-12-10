package com.akhil.library.loan.error;

public class BookNotFoundException extends RuntimeException {

    public BookNotFoundException(Long bookId) {
        super("Book with id " + bookId + " was not found");
    }
}
