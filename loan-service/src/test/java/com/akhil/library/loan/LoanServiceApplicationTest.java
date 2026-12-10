package com.akhil.library.loan;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Starts the full application context (REST client, JPA, web layer) to check the wiring.
 * No call reaches book-service here.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LoanServiceApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void unknownLoanReturns404() throws Exception {
        mockMvc.perform(get("/api/loans/12345"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Loan with id 12345 was not found"));
    }
}
