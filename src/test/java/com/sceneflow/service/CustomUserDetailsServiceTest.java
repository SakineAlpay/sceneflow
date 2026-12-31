package com.sceneflow.service;

import com.sceneflow.entity.User;
import com.sceneflow.enums.Role;
import com.sceneflow.repository.UserRepository;
import com.sceneflow.service.impl.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final CustomUserDetailsService service = new CustomUserDetailsService(users);

    @Test void inactiveAccountStaysDisabledAndKeepsRole() {
        var user = User.builder().email("film@example.org").password("encoded")
                .role(Role.CREW_MEMBER).active(false).build();
        when(users.findByEmail("film@example.org")).thenReturn(Optional.of(user));
        var details = service.loadUserByUsername(" FILM@example.org ");
        assertFalse(details.isEnabled());
        assertEquals(1, details.getAuthorities().size());
        assertEquals("ROLE_CREW_MEMBER", details.getAuthorities().iterator().next().getAuthority());
    }

    @Test void unknownAccountRejected() {
        when(users.findByEmail("unknown@example.org")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("unknown@example.org"));
    }
}
