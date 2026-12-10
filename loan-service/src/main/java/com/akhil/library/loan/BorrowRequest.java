package com.akhil.library.loan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BorrowRequest(@NotNull Long bookId, @NotBlank @Size(max = 40) String memberId) {
}
