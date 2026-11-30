package com.example.videogamesshop.service;

import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.security.bootstrap-admin.username:}")
    private String adminUsername;

    @Value("${app.security.bootstrap-admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminUsername) || !StringUtils.hasText(adminPassword)) {
            return;
        }
        String normalizedUsername = adminUsername.trim();
        if (userRepository.countByRole(UserRole.ADMIN) > 0) {
            return;
        }
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            log.warn("Skipping bootstrap admin creation because username [{}] already exists",
                    normalizedUsername);
            return;
        }

        User admin = new User();
        admin.setUsername(normalizedUsername);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);
        log.info("Bootstrapped initial admin account [{}]", normalizedUsername);
    }
}
