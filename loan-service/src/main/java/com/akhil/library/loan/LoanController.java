package com.akhil.library.loan;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/loans")
@Tag(name = "Loans", description = "Borrow and return books")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    @Operation(summary = "Borrow a book (takes a copy from book-service)")
    public ResponseEntity<LoanResponse> borrow(@Valid @RequestBody BorrowRequest request) {
        LoanResponse loan = loanService.borrow(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(loan.id()).toUri();
        return ResponseEntity.created(location).body(loan);
    }

    @PostMapping("/{id}/return")
    @Operation(summary = "Return a borrowed book (puts the copy back in book-service)")
    public LoanResponse returnBook(@PathVariable Long id) {
        return loanService.returnBook(id);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one loan")
    public LoanResponse getById(@PathVariable Long id) {
        return loanService.getById(id);
    }

    @GetMapping
    @Operation(summary = "List loans, optionally for one member")
    public List<LoanResponse> list(@RequestParam(required = false) String memberId) {
        return loanService.list(memberId);
    }
}
