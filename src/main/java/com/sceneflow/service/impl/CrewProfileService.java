package com.sceneflow.service.impl;

import com.sceneflow.enums.Role;
import com.sceneflow.service.UserService;
import lombok.RequiredArgsConstructor;
import java.nio.charset.StandardCharsets;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CrewProfileService {
    private final UserService users;
    private final PasswordEncoder encoder;

    @Transactional
    public void rename(String email,String name) {
        String value=name.strip();
        if(value.length()<3 || value.length()>100 || value.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Ad soyad 3–100 karakter olmalıdır.");
        account(email).setFullName(value);
    }

    @Transactional
    public void changePassword(String email,String current,String password,String repeat) {
        var user=account(email);
        if(current.isBlank() || current.getBytes(StandardCharsets.UTF_8).length>72
                || !encoder.matches(current,user.getPassword()))
            throw new IllegalArgumentException("Mevcut şifre yanlış.");
        if(password.isBlank() || password.length()<8 || password.length()>64
                || password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Yeni şifre 8–64 karakter ve en fazla 72 bayt olmalıdır.");
        if(!password.equals(repeat))
            throw new IllegalArgumentException("Yeni şifreler eşleşmiyor.");
        if(password.equals(current))
            throw new IllegalArgumentException("Yeni şifre mevcut şifreden farklı olmalıdır.");
        user.setPassword(encoder.encode(password));
    }

    private com.sceneflow.entity.User account(String email) {
        var user=users.findByEmail(email);
        if(!user.isActive() || user.getRole()!=Role.CREW_MEMBER)
            throw new AccessDeniedException("Hesap düzenleme yetkisi yok.");
        return user;
    }
}
