package com.akhil.library.loan;

import com.akhil.library.loan.error.BookServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LoanController.class)
class LoanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoanService loanService;

    @Test
    void borrowReturns201() throws Exception {
        LocalDate today = LocalDate.of(2026, 3, 2);
        when(loanService.borrow(any())).thenReturn(new LoanResponse(
                5L, 1L, "Effective Java", "M-101", today, today.plusDays(14), null, LoanStatus.ACTIVE, false));

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookId": 1, "memberId": "M-101"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dueOn").value("2026-03-16"));
    }

    @Test
    void bookServiceOutageReturns503() throws Exception {
        when(loanService.borrow(any()))
                .thenThrow(new BookServiceUnavailableException(new RuntimeException("Connection refused")));

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookId": 1, "memberId": "M-101"}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Dependency unavailable"));
    }

    @Test
    void missingFieldsAreRejected() throws Exception {
        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.bookId").exists())
                .andExpect(jsonPath("$.errors.memberId").exists());

        verifyNoInteractions(loanService);
    }
}
