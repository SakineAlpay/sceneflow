package com.sceneflow.dto;

import com.sceneflow.enums.SceneStatus;
import com.sceneflow.enums.SceneType;
import com.sceneflow.enums.TimeOfDay;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SceneRequest {

    @NotNull(message = "Sahne numarası girilmelidir.")
    @Min(value = 1, message = "Sahne numarası en az 1 olmalıdır.")
    private Integer sceneNumber;

    @NotBlank(message = "Sahne adı boş bırakılamaz.")
    @Size(min = 2, max = 150,
            message = "Sahne adı 2-150 karakter arasında olmalıdır.")
    private String title;

    @NotBlank(message = "Sahne açıklaması boş bırakılamaz.")
    @Size(max = 2000,
            message = "Açıklama en fazla 2000 karakter olabilir.")
    private String description;

    @NotBlank(message = "Çekim mekânı boş bırakılamaz.")
    @Size(max = 200,
            message = "Çekim mekânı en fazla 200 karakter olabilir.")
    private String location;

    @NotNull(message = "Zaman dilimi seçilmelidir.")
    private TimeOfDay timeOfDay;

    @NotNull(message = "Sahne türü seçilmelidir.")
    private SceneType sceneType;

    @NotNull(message = "Tahmini çekim süresi girilmelidir.")
    @Min(value = 1, message = "Çekim süresi en az 1 dakika olmalıdır.")
    private Integer estimatedDuration;

    @NotNull(message = "Sahne durumu seçilmelidir.")
    private SceneStatus status = SceneStatus.PLANNED;
}