package com.sceneflow.dto;

import com.sceneflow.enums.ShootingStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
public class ShootingScheduleRequest {

    @NotNull(message = "Sahne seçilmelidir.")
    private Long sceneId;

    @NotNull(message = "Çekim başlangıç zamanı girilmelidir.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startAt;

    @NotNull(message = "Çekim bitiş zamanı girilmelidir.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endAt;

    @NotNull(message = "Çekim durumu seçilmelidir.")
    private ShootingStatus status = ShootingStatus.PLANNED;

    @Size(max = 2000,
            message = "Notlar en fazla 2000 karakter olabilir.")
    private String notes;
}