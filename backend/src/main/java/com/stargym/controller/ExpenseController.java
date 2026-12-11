package com.stargym.controller;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.ExpenseDtos.*;
import com.stargym.service.ExpenseService;
import com.stargym.util.PageUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/expenses")
@PreAuthorize("hasRole('OWNER')")
public class ExpenseController {
    private static final Set<String> SORTS = Set.of("expenseDate", "amount");
    private final ExpenseService service;

    public ExpenseController(ExpenseService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@Valid @RequestBody ExpenseRequest r) { return service.create(r); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }

    @GetMapping
    public PageResponse<ExpenseResponse> list(@RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return service.list(PageUtil.of(page, size, "expenseDate", "desc", SORTS, "expenseDate"));
    }
}
