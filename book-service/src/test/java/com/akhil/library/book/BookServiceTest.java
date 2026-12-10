package com.akhil.library.book;

import com.akhil.library.book.error.BookNotFoundException;
import com.akhil.library.book.error.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    private final Book cleanCode = new Book("9780132350884", "Clean Code", "Robert C. Martin", 1);

    @Test
    void checkoutReturnsTheUpdatedBook() {
        when(bookRepository.takeCopy(3L)).thenReturn(1);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(cleanCode));

        assertThat(bookService.checkout(3L).title()).isEqualTo("Clean Code");
    }

    @Test
    void checkoutFailsWhenNoCopyIsFree() {
        when(bookRepository.takeCopy(3L)).thenReturn(0);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(cleanCode));

        assertThatThrownBy(() -> bookService.checkout(3L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No copies of 'Clean Code' are available");
    }

    @Test
    void checkoutOfUnknownBookIsNotFound() {
        when(bookRepository.takeCopy(9L)).thenReturn(0);
        when(bookRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.checkout(9L)).isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void returnFailsWhenAllCopiesAreIn() {
        when(bookRepository.putBackCopy(3L)).thenReturn(0);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(cleanCode));

        assertThatThrownBy(() -> bookService.returnCopy(3L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRejectsDuplicateIsbn() {
        when(bookRepository.existsByIsbn("9780132350884")).thenReturn(true);

        assertThatThrownBy(() -> bookService.create(
                new BookRequest("9780132350884", "Clean Code", "Robert C. Martin", 2)))
                .isInstanceOf(BusinessRuleException.class);
        verify(bookRepository, never()).save(any());
    }
}
