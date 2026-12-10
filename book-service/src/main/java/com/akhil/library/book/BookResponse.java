package com.akhil.library.book;

public record BookResponse(Long id, String isbn, String title, String author, int totalCopies, int availableCopies) {

    public static BookResponse from(Book book) {
        return new BookResponse(book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(),
                book.getTotalCopies(), book.getAvailableCopies());
    }
}
