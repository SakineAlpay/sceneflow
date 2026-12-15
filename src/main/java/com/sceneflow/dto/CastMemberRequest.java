package com.sceneflow.dto;

import com.sceneflow.enums.CastStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CastMemberRequest {

    @NotBlank(message = "Oyuncu adı boş bırakılamaz.")
    @Size(min = 2, max = 150,
            message = "Oyuncu adı 2-150 karakter arasında olmalıdır.")
    private String fullName;

    @NotBlank(message = "Karakter adı boş bırakılamaz.")
    @Size(max = 150,
            message = "Karakter adı en fazla 150 karakter olabilir.")
    private String characterName;

    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    @Size(max = 150)
    private String email;

    @Size(max = 30,
            message = "Telefon numarası en fazla 30 karakter olabilir.")
    private String phone;

    @NotNull(message = "Günlük ücret girilmelidir.")
    @DecimalMin(value = "0.0",
            message = "Günlük ücret negatif olamaz.")
    @Digits(integer = 13, fraction = 2,
            message = "Geçerli bir ücret giriniz.")
    private BigDecimal dailyRate;

    @NotNull(message = "Oyuncu durumu seçilmelidir.")
    private CastStatus status = CastStatus.PLANNED;

    @Size(max = 2000,
            message = "Notlar en fazla 2000 karakter olabilir.")
    private String notes;
}