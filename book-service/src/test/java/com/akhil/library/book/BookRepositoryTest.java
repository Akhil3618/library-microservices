package com.akhil.library.book;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BookRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Test
    void takeCopyStopsAtZero() {
        Book book = bookRepository.save(new Book("1111111111", "Two Copy Book", "Author", 2));

        assertThat(bookRepository.takeCopy(book.getId())).isEqualTo(1);
        assertThat(bookRepository.takeCopy(book.getId())).isEqualTo(1);
        assertThat(bookRepository.takeCopy(book.getId())).isZero();
        assertThat(bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies()).isZero();
    }

    @Test
    void putBackCopyStopsAtTotal() {
        Book book = bookRepository.save(new Book("2222222222", "One Copy Book", "Author", 1));

        assertThat(bookRepository.putBackCopy(book.getId())).isZero();
        bookRepository.takeCopy(book.getId());
        assertThat(bookRepository.putBackCopy(book.getId())).isEqualTo(1);
        assertThat(bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies()).isEqualTo(1);
    }

    @Test
    void unknownIdUpdatesNothing() {
        assertThat(bookRepository.takeCopy(999L)).isZero();
    }
}
