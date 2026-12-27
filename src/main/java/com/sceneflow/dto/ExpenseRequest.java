package com.sceneflow.dto;

import com.sceneflow.enums.ExpenseCategory;
import com.sceneflow.enums.ExpenseStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class ExpenseRequest {

    @NotBlank(message = "Harcama adı boş bırakılamaz.")
    @Size(min = 2, max = 150,
            message = "Harcama adı 2-150 karakter arasında olmalıdır.")
    private String title;

    @NotNull(message = "Harcama kategorisi seçilmelidir.")
    private ExpenseCategory category;

    @NotNull(message = "Harcama tutarı girilmelidir.")
    @DecimalMin(value = "0.01",
            message = "Harcama tutarı sıfırdan büyük olmalıdır.")
    @Digits(integer = 13, fraction = 2,
            message = "Geçerli bir harcama tutarı giriniz.")
    private BigDecimal amount;

    @NotNull(message = "Harcama tarihi girilmelidir.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expenseDate = LocalDate.now();

    @NotNull(message = "Ödeme durumu seçilmelidir.")
    private ExpenseStatus status = ExpenseStatus.PENDING;

    @Size(max = 150,
            message = "Alıcı bilgisi en fazla 150 karakter olabilir.")
    private String recipient;

    @Size(max = 2000,
            message = "Notlar en fazla 2000 karakter olabilir.")
    private String notes;

    private boolean automatic;

    @Digits(integer=13, fraction=2)
    @DecimalMin("0.01")
    private BigDecimal unitPrice;
}