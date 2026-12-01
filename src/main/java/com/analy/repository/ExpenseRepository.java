package com.analy.repository;

import com.analy.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByUserIdAndArchivedFalseOrderById(Long userId);

    Optional<Expense> findByIdAndUserIdAndArchivedFalse(Long id, Long userId);

    void deleteByCategoryId(Long categoryId);
}
