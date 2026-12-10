package com.akhil.library.book;

import com.akhil.library.book.error.BookNotFoundException;
import com.akhil.library.book.error.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @Test
    void checkoutReturnsUpdatedAvailability() throws Exception {
        when(bookService.checkout(1L))
                .thenReturn(new BookResponse(1L, "9780134685991", "Effective Java", "Joshua Bloch", 3, 2));

        mockMvc.perform(post("/api/books/1/checkout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableCopies").value(2));
    }

    @Test
    void checkoutWithNoCopiesReturns409() throws Exception {
        when(bookService.checkout(3L)).thenThrow(new BusinessRuleException("No copies of 'Clean Code' are available"));

        mockMvc.perform(post("/api/books/3/checkout"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No copies of 'Clean Code' are available"));
    }

    @Test
    void unknownBookReturns404() throws Exception {
        when(bookService.checkout(9L)).thenThrow(new BookNotFoundException(9L));

        mockMvc.perform(post("/api/books/9/checkout"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidBookIsRejected() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn": "", "title": "Untitled", "author": "Someone", "totalCopies": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").exists())
                .andExpect(jsonPath("$.errors.totalCopies").exists());

        verifyNoInteractions(bookService);
    }
}
