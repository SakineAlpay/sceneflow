package com.sceneflow.dto;

import com.sceneflow.enums.CrewDepartment;
import com.sceneflow.enums.CrewStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CrewMemberRequest {

    @NotBlank(message = "Ekip üyesinin adı boş bırakılamaz.")
    @Size(min = 2, max = 150,
            message = "Ad soyad 2-150 karakter arasında olmalıdır.")
    private String fullName;

    @NotNull(message = "Departman seçilmelidir.")
    private CrewDepartment department;

    @NotBlank(message = "Görev bilgisi boş bırakılamaz.")
    @Size(max = 150,
            message = "Görev bilgisi en fazla 150 karakter olabilir.")
    private String position;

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

    @NotNull(message = "Ekip üyesinin durumu seçilmelidir.")
    private CrewStatus status = CrewStatus.PLANNED;

    @Size(max = 2000,
            message = "Notlar en fazla 2000 karakter olabilir.")
    private String notes;
}