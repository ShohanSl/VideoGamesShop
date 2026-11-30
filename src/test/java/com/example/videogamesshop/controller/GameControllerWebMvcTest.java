package com.example.videogamesshop.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.videogamesshop.config.WebConfig;
import com.example.videogamesshop.dto.game.GameCatalogResponse;
import com.example.videogamesshop.dto.game.GameFullResponse;
import com.example.videogamesshop.security.AppUserDetailsService;
import com.example.videogamesshop.security.JwtAccessDeniedHandler;
import com.example.videogamesshop.security.JwtAuthenticationEntryPoint;
import com.example.videogamesshop.security.JwtService;
import com.example.videogamesshop.security.PasswordConfig;
import com.example.videogamesshop.security.SecurityConfig;
import com.example.videogamesshop.service.GameService;
import com.example.videogamesshop.service.RevokedTokenService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GameController.class)
@Import({
        WebConfig.class,
        SecurityConfig.class,
        PasswordConfig.class,
        JwtAuthenticationEntryPoint.class,
        JwtAccessDeniedHandler.class
})
class GameControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameService gameService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private RevokedTokenService revokedTokenService;

    @MockitoBean
    private AppUserDetailsService userDetailsService;

    @Test
    void shouldAllowAuthenticatedUserToListGames() throws Exception {
        GameCatalogResponse item = new GameCatalogResponse(
                1L, "Hades", new BigDecimal("24.99"),
                LocalDate.of(2020, 9, 17), "Roguelike",
                1L, "Supergiant", 2L, "Supergiant", List.of()
        );
        when(gameService.getCatalog(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(item)));

        mockMvc.perform(get("/api/games").with(user("buyer").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Hades"));
    }

    @Test
    void shouldRejectNonAdminCreateGameAndValidateAdminPayload() throws Exception {
        String validPayload = """
                {
                  "title": "Hades II",
                  "price": 29.99,
                  "releaseDate": "2024-05-06",
                  "description": "Sequel",
                  "developerId": 1,
                  "publisherId": 2,
                  "categoryIds": [1]
                }
                """;

        mockMvc.perform(post("/api/games")
                        .with(user("buyer").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/games")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "price": -5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        GameFullResponse created = new GameFullResponse(
                9L, "Hades II", new BigDecimal("29.99"),
                LocalDate.of(2024, 5, 6), "Sequel",
                1L, "Supergiant", 2L, "Supergiant", List.of()
        );
        when(gameService.createGame(any())).thenReturn(created);

        mockMvc.perform(post("/api/games")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9));
    }
}
