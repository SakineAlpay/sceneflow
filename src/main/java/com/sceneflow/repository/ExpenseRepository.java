package com.sceneflow.repository;

import com.sceneflow.entity.Expense;
import com.sceneflow.enums.ExpenseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseRepository
        extends JpaRepository<Expense, Long> {

    List<Expense> findByFilmProjectIdOrderByExpenseDateDescIdDesc(
            Long projectId);

    Optional<Expense> findByIdAndFilmProjectId(
            Long id, Long projectId);

    long countByFilmProjectId(Long projectId);

    long countByFilmProjectIdAndStatus(
            Long projectId, ExpenseStatus status);
}