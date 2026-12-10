package com.akhil.library.loan.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * The part of book-service's response that loan-service needs. Extra fields are ignored,
 * so book-service can add fields without breaking this service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookSummary(Long id, String title, int availableCopies) {
}
