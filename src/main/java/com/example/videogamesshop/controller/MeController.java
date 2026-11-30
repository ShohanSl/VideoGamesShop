package com.example.videogamesshop.controller;

import com.example.videogamesshop.dto.user.UserFullResponse;
import com.example.videogamesshop.security.JwtPrincipal;
import com.example.videogamesshop.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@Tag(name = "Profile", description = "Self-service endpoints for authenticated user")
public class MeController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Get current authenticated user profile and library")
    public UserFullResponse getProfile(@AuthenticationPrincipal JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        return userService.getCurrentUserProfile(principal.userId());
    }
}
