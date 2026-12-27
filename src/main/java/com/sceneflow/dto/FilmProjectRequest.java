package com.sceneflow.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class FilmProjectRequest {

    private org.springframework.web.multipart.MultipartFile poster;

    @NotBlank(message = "Film adı boş bırakılamaz.")
    @Size(min = 2, max = 150,
            message = "Film adı 2-150 karakter arasında olmalıdır.")
    private String title;

    @NotBlank(message = "Film türü seçilmelidir.")
    @Size(max = 100)
    private String genre;

    @NotBlank(message = "Film formatı seçilmelidir.")
    @Size(max = 50)
    private String filmType;

    @NotBlank(message = "Film açıklaması boş bırakılamaz.")
    @Size(max = 2000,
            message = "Açıklama en fazla 2000 karakter olabilir.")
    private String description;

    @NotNull(message = "Başlangıç tarihi seçilmelidir.")
    @FutureOrPresent(message = "Başlangıç tarihi geçmişte olamaz.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull(message = "Bitiş tarihi seçilmelidir.")
    @FutureOrPresent(message = "Bitiş tarihi geçmişte olamaz.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotNull(message = "Proje bütçesi girilmelidir.")
    @DecimalMin(value = "0.00",
            message = "Bütçe negatif olamaz.")
    @Digits(integer = 13, fraction = 2,
            message = "Geçerli bir bütçe tutarı giriniz.")
    private BigDecimal totalBudget;
}