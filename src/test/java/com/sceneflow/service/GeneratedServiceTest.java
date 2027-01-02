package com.sceneflow.service;

import com.sceneflow.dto.ExpenseRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.ExpenseCategory;
import com.sceneflow.enums.ExpenseStatus;
import com.sceneflow.repository.ExpenseRepository;
import com.sceneflow.service.impl.BudgetEstimator;
import com.sceneflow.service.impl.ExpenseServiceImpl;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeneratedServiceTest {
    @Mock private BudgetEstimator estimator;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private FilmProjectService filmProjectService;
    @InjectMocks private ExpenseServiceImpl expenseService;

    @ParameterizedTest
    @ValueSource(strings = {"0", "-0.01", "1.00"})    void otomatikUlasimIcinPozitifOlmayanBirimFiyatReddedilir(String price) {
        Long projectId = 1L;
        String email = "yonetmen@sceneflow.com";
        FilmProject project = new FilmProject();
        project.setId(projectId);
        ExpenseRequest request = new ExpenseRequest();
        request.setTitle("Ulaşım Masrafı");
        request.setCategory(ExpenseCategory.TRANSPORTATION);
        request.setAmount(new BigDecimal("500.00"));
        request.setExpenseDate(LocalDate.now());
        request.setStatus(ExpenseStatus.PENDING);
        request.setAutomatic(true);
        request.setUnitPrice(new BigDecimal(price));
        when(filmProjectService.getProjectById(projectId, email)).thenReturn(project);

        var error = assertThrows(IllegalArgumentException.class,
                () -> expenseService.createExpense(projectId, request, email));
        assertEquals("Otomatik hesap için birim fiyat girin.", error.getMessage());
        verifyNoInteractions(expenseRepository);
    }
}
