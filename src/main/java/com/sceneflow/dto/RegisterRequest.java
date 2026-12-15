package com.sceneflow.dto;

import com.sceneflow.enums.Role;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank(message = "Ad soyad boş bırakılamaz.")
    @Size(min = 3, max = 100)
    private String fullName;

    @NotBlank(message = "E-posta boş bırakılamaz.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Şifre boş bırakılamaz.")
    @Size(min = 8, max = 64, message = "Şifre 8-64 karakter arasında olmalıdır.")
    private String password;

    @NotBlank(message = "Şifre tekrarı boş bırakılamaz.")
    private String confirmPassword;

    @NotNull(message = "Kullanıcı rolü seçilmelidir.")
    private Role role;
}