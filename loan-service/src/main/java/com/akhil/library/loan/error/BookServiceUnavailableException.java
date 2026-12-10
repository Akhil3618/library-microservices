package com.akhil.library.loan.error;

public class BookServiceUnavailableException extends RuntimeException {

    public BookServiceUnavailableException(Throwable cause) {
        super("book-service is not reachable right now, please try again later", cause);
    }
}
