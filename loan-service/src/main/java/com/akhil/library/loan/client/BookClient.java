package com.akhil.library.loan.client;

import com.akhil.library.loan.error.BookNotFoundException;
import com.akhil.library.loan.error.BookServiceUnavailableException;
import com.akhil.library.loan.error.BusinessRuleException;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Calls book-service and translates its HTTP errors into this service's exceptions,
 * so the rest of loan-service never deals with HTTP details.
 */
@Component
public class BookClient {

    private final RestClient restClient;

    public BookClient(RestClient bookServiceRestClient) {
        this.restClient = bookServiceRestClient;
    }

    /**
     * Takes one copy of the book.
     */
    public BookSummary checkout(Long bookId) {
        return post("/api/books/{id}/checkout", bookId);
    }

    /**
     * Puts one copy of the book back.
     */
    public BookSummary returnCopy(Long bookId) {
        return post("/api/books/{id}/return", bookId);
    }

    private BookSummary post(String path, Long bookId) {
        try {
            return restClient.post()
                    .uri(path, bookId)
                    .retrieve()
                    .body(BookSummary.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new BookNotFoundException(bookId);
        } catch (HttpClientErrorException.Conflict e) {
            throw new BusinessRuleException(detailOf(e));
        } catch (ResourceAccessException | HttpServerErrorException e) {
            // Connection refused, timeout, or a 5xx from book-service.
            throw new BookServiceUnavailableException(e);
        }
    }

    /**
     * book-service answers errors with a problem detail; reuse its "detail" message.
     */
    private static String detailOf(RestClientResponseException e) {
        try {
            ProblemDetail problem = e.getResponseBodyAs(ProblemDetail.class);
            if (problem != null && problem.getDetail() != null) {
                return problem.getDetail();
            }
        } catch (RuntimeException ignored) {
            // fall through to the generic message
        }
        return "book-service rejected the request";
    }
}
