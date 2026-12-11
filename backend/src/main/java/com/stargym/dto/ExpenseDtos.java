package com.stargym.dto;

import com.stargym.entity.Expense;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ExpenseDtos {
    private ExpenseDtos() {}

    public record ExpenseRequest(
            @NotBlank(message = "Category is required") @Size(max = 40) String category,
            @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
            @NotNull(message = "Date is required") LocalDate expenseDate,
            @Size(max = 300) String description) {}

    public record ExpenseResponse(Long id, String category, BigDecimal amount, LocalDate expenseDate,
                                  String description, String recordedBy) {
        public static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(e.getId(), e.getCategory(), e.getAmount(), e.getExpenseDate(),
                    e.getDescription(), e.getRecordedBy());
        }
    }
}
