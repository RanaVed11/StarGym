package com.stargym.service;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.ExpenseDtos.*;
import com.stargym.entity.Expense;
import com.stargym.repository.ExpenseRepository;
import com.stargym.security.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ExpenseService {
    private final ExpenseRepository repo;
    private final AuditService audit;

    public ExpenseService(ExpenseRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    public ExpenseResponse create(ExpenseRequest r) {
        Expense e = new Expense();
        e.setCategory(r.category().trim());
        e.setAmount(r.amount());
        e.setExpenseDate(r.expenseDate());
        e.setDescription(r.description());
        e.setRecordedBy(SecurityUtils.currentUsername());
        e = repo.save(e);
        audit.log("EXPENSE_RECORDED", "Expense", e.getId(), e.getCategory() + " Rs " + e.getAmount());
        return ExpenseResponse.from(e);
    }

    /** Expenses are the owner's own bookkeeping (not member payments), so deleting one is allowed and audited. */
    public void delete(Long id) {
        Expense e = repo.findById(id).orElseThrow(() -> new com.stargym.exception.NotFoundException("Expense not found"));
        repo.delete(e);
        audit.log("EXPENSE_DELETED", "Expense", id, e.getCategory() + " Rs " + e.getAmount());
    }

    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> list(Pageable pageable) {
        return PageResponse.of(repo.findAll(pageable), ExpenseResponse::from);
    }
}
