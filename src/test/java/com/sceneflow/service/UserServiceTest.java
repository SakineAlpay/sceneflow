package com.sceneflow.service;

import com.sceneflow.dto.RegisterRequest;
import com.sceneflow.entity.User;
import com.sceneflow.repository.UserRepository;
import com.sceneflow.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final UserServiceImpl service = new UserServiceImpl(users, encoder);

    private RegisterRequest request(String password) {
        var form = new RegisterRequest();
        form.setFullName("  Test Kullanıcı  ");
        form.setEmail("  FILM@example.org ");
        form.setPassword(password);
        form.setConfirmPassword(password);
        return form;
    }

    @Test
    void yetmisIkiBaytKabulEdilirVeEpostaDuzenlenir() {
        String password = "ş".repeat(36);
        when(encoder.encode(password)).thenReturn("encoded");
        service.register(request(password));
        verify(users).save(argThat(user -> "film@example.org".equals(user.getEmail())
                && "encoded".equals(user.getPassword())));
    }

    @Test
    void yetmisUcBaytReddedilir() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register(request("ş".repeat(36) + "a")));
        verify(users, never()).save(any(User.class));
        verifyNoInteractions(encoder);
    }

    @Test
    void tekrarKayitEngellenir() {
        when(users.existsByEmail("film@example.org")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.register(request("test1234")));
        verify(users, never()).save(any(User.class));
    }

    @Test
    void farkliSifrelerReddedilir() {
        var form = request("test1234");
        form.setConfirmPassword("test5678");
        assertThrows(IllegalArgumentException.class, () -> service.register(form));
        verify(users, never()).save(any(User.class));
    }
}
