package com.akhil.library.loan.client;

import com.akhil.library.loan.error.BookNotFoundException;
import com.akhil.library.loan.error.BookServiceUnavailableException;
import com.akhil.library.loan.error.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Checks how BookClient handles each kind of answer from book-service,
 * using a fake server instead of a running book-service.
 */
class BookClientTest {

    private MockRestServiceServer server;
    private BookClient bookClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://book-service");
        server = MockRestServiceServer.bindTo(builder).build();
        bookClient = new BookClient(builder.build());
    }

    @Test
    void checkoutReadsTheBookFromTheResponse() {
        server.expect(requestTo("http://book-service/api/books/1/checkout"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"id": 1, "isbn": "9780134685991", "title": "Effective Java",
                         "author": "Joshua Bloch", "totalCopies": 3, "availableCopies": 2}
                        """, MediaType.APPLICATION_JSON));

        BookSummary book = bookClient.checkout(1L);

        assertThat(book.title()).isEqualTo("Effective Java");
        assertThat(book.availableCopies()).isEqualTo(2);
        server.verify();
    }

    @Test
    void conflictBecomesBusinessRuleWithBookServiceMessage() {
        server.expect(requestTo("http://book-service/api/books/3/checkout"))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("""
                                {"title": "Business rule violated", "status": 409,
                                 "detail": "No copies of 'Clean Code' are available"}
                                """));

        assertThatThrownBy(() -> bookClient.checkout(3L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No copies of 'Clean Code' are available");
    }

    @Test
    void notFoundBecomesBookNotFound() {
        server.expect(requestTo("http://book-service/api/books/9/checkout"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> bookClient.checkout(9L)).isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void connectionErrorBecomesServiceUnavailable() {
        server.expect(requestTo("http://book-service/api/books/1/return"))
                .andRespond(withException(new IOException("Connection refused")));

        assertThatThrownBy(() -> bookClient.returnCopy(1L)).isInstanceOf(BookServiceUnavailableException.class);
    }

    @Test
    void serverErrorBecomesServiceUnavailable() {
        server.expect(requestTo("http://book-service/api/books/1/return"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> bookClient.returnCopy(1L)).isInstanceOf(BookServiceUnavailableException.class);
    }
}
