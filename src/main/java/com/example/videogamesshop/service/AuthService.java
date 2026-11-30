package com.example.videogamesshop.service;

import com.example.videogamesshop.dto.auth.AuthResponse;
import com.example.videogamesshop.dto.auth.LoginRequest;
import com.example.videogamesshop.dto.auth.RegisterRequest;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.exception.DuplicateResourceException;
import com.example.videogamesshop.repository.UserRepository;
import com.example.videogamesshop.security.AppUserDetails;
import com.example.videogamesshop.security.JwtPrincipal;
import com.example.videogamesshop.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RevokedTokenService revokedTokenService;

    public AuthResponse authenticate(LoginRequest request) {
        String normalizedUsername = request.getUsername() == null ? null : request.getUsername().trim();
        AppUserDetails userDetails = authenticateUserDetails(normalizedUsername, request.getPassword());
        JwtPrincipal principal = new JwtPrincipal(
                userDetails.userId(),
                userDetails.getUsername(),
                userDetails.role()
        );
        return new AuthResponse(
                jwtService.generateToken(principal),
                principal.role(),
                userDetails.userId(),
                userDetails.getUsername()
        );
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRole.USER);
        User saved = userRepository.save(user);

        JwtPrincipal principal = new JwtPrincipal(saved.getId(), saved.getUsername(), saved.getRole().name());
        return new AuthResponse(
                jwtService.generateToken(principal),
                principal.role(),
                saved.getId(),
                saved.getUsername()
        );
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new BadCredentialsException("Invalid credentials");
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        revokedTokenService.revoke(token);
    }

    private AppUserDetails authenticateUserDetails(String username, String password) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, password)
            );
            return (AppUserDetails) authentication.getPrincipal();
        } catch (BadCredentialsException ex) {
            log.warn("Authentication failed for username [{}]", username);
            throw new BadCredentialsException("Invalid credentials");
        }
    }
}
