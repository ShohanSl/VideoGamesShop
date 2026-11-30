package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BootstrapAndSeederTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminBootstrapRunner adminBootstrapRunner;

    @Test
    void shouldSkipBootstrapWhenCredentialsBlank() {
        ReflectionTestUtils.setField(adminBootstrapRunner, "adminUsername", "");
        ReflectionTestUtils.setField(adminBootstrapRunner, "adminPassword", "");

        adminBootstrapRunner.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldBootstrapAdminWhenMissingAndConfigured() {
        ReflectionTestUtils.setField(adminBootstrapRunner, "adminUsername", "admin");
        ReflectionTestUtils.setField(adminBootstrapRunner, "adminPassword", "AdminPass123!");
        when(userRepository.countByRole(UserRole.ADMIN)).thenReturn(0L);
        when(userRepository.existsByUsernameIgnoreCase("admin")).thenReturn(false);
        when(passwordEncoder.encode("AdminPass123!")).thenReturn("encoded");

        adminBootstrapRunner.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("admin", captor.getValue().getUsername());
        assertEquals("encoded", captor.getValue().getPasswordHash());
        assertEquals(UserRole.ADMIN, captor.getValue().getRole());
    }
}
