package com.example.videogamesshop;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.entity.Developer;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Order;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.entity.RevokedToken;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.CategoryRepository;
import com.example.videogamesshop.repository.DeveloperRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.PublisherRepository;
import com.example.videogamesshop.repository.RevokedTokenRepository;
import com.example.videogamesshop.repository.UserRepository;
import com.example.videogamesshop.service.RevokedTokenService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VideoGamesShopApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private PublisherRepository publisherRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RevokedTokenRepository revokedTokenRepository;

    @Autowired
    private RevokedTokenService revokedTokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Developer developer;
    private Game gameAlpha;
    private Game gameZeta;
    private Long adminUserId;

    @BeforeEach
    void setUp() {
        cartRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.deleteAll();
        gameRepository.deleteAll();
        categoryRepository.deleteAll();
        publisherRepository.deleteAll();
        developerRepository.deleteAll();
        revokedTokenRepository.deleteAll();

        developer = new Developer();
        developer.setName("Larian Studios");
        developer.setCountry("Belgium");
        developer.setFoundedDate(LocalDate.of(1996, 10, 1));
        developer = developerRepository.save(developer);

        Publisher publisher = new Publisher();
        publisher.setName("Bandai Namco");
        publisher.setCountry("Japan");
        publisher.setFoundedDate(LocalDate.of(1955, 6, 1));
        publisher = publisherRepository.save(publisher);

        Category rpg = new Category();
        rpg.setName("RPG");
        rpg = categoryRepository.save(rpg);

        gameZeta = new Game();
        gameZeta.setTitle("Zelda Demo");
        gameZeta.setPrice(new BigDecimal("59.99"));
        gameZeta.setReleaseDate(LocalDate.of(2023, 5, 12));
        gameZeta.setDescription("Adventure game");
        gameZeta.setDeveloper(developer);
        gameZeta.setPublisher(publisher);
        gameZeta.setCategories(Set.of(rpg));
        gameZeta = gameRepository.save(gameZeta);

        gameAlpha = new Game();
        gameAlpha.setTitle("Alpha Protocol");
        gameAlpha.setPrice(new BigDecimal("19.99"));
        gameAlpha.setReleaseDate(LocalDate.of(2010, 5, 28));
        gameAlpha.setDescription("Spy RPG");
        gameAlpha.setDeveloper(developer);
        gameAlpha.setPublisher(publisher);
        gameAlpha.setCategories(Set.of(rpg));
        gameAlpha = gameRepository.save(gameAlpha);

        User admin = new User();
        admin.setUsername("admin");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.setRole(UserRole.ADMIN);
        adminUserId = userRepository.save(admin).getId();
    }

    @Test
    void shouldRejectLoginBootstrapAndSupportRegistrationAndLogoutRevocation() throws Exception {
        userRepository.deleteAll();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"AttackerPassword123!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        assertEquals(0L, userRepository.countByRole(UserRole.ADMIN));

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"player_one","password":"StrongPass123!"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.username").value("player_one"))
                .andReturn();

        String token = objectMapper.readTree(registerResult.getResponse().getContentAsString())
                .get("token").asText();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"player_one","password":"StrongPass123!"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT_ERROR"))
                .andExpect(jsonPath("$.message", not(containsString("constraint"))));

        revokedTokenRepository.save(new RevokedToken("expired-jti", Instant.now().minusSeconds(60)));

        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("player_one"));

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());

        revokedTokenService.cleanupExpired();
        assertFalse(revokedTokenRepository.existsById("expired-jti"));
    }

    @Test
    void shouldEnforceRoleAndOwnershipRulesWithProperStatusCodes() throws Exception {
        String userToken = registerAndGetToken("buyer_user", "StrongPass123!");

        mockMvc.perform(get("/api/games"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/developers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/users/" + adminUserId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/games?sort=nonExistentField")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REQUEST_ERROR"));
    }

    @Test
    void shouldRunFullCartCheckoutPaymentAndCancellationWorkflow() throws Exception {
        String buyerToken = registerAndGetToken("shop_customer", "StrongPass123!");
        String otherToken = registerAndGetToken("other_customer", "StrongPass123!");
        String adminToken = loginAndGetToken("admin", "AdminPass123!");

        mockMvc.perform(get("/api/games?sort=title,asc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Alpha Protocol", "Zelda Demo")));

        // Add two games to cart
        mockMvc.perform(post("/api/cart/items/" + gameAlpha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemCount").value(1));

        mockMvc.perform(post("/api/cart/items/" + gameZeta.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemCount").value(2))
                .andExpect(jsonPath("$.totalAmount").value(79.98));

        // Duplicate in cart is rejected
        mockMvc.perform(post("/api/cart/items/" + gameAlpha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isConflict());

        // Checkout creates PENDING order and clears cart, library is still empty
        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(79.98))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andReturn();

        JsonNode orderJson = objectMapper.readTree(orderResult.getResponse().getContentAsString());
        long orderId = orderJson.get("id").asLong();

        mockMvc.perform(get("/api/cart")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(0));

        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.games", hasSize(0)));

        // Cannot re-add game awaiting payment
        mockMvc.perform(post("/api/cart/items/" + gameAlpha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isConflict());

        // Another user cannot view or pay this order
        mockMvc.perform(get("/api/orders/" + orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/orders/" + orderId + "/pay")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        // Pay order -> status becomes PAID and games unlock in library
        mockMvc.perform(post("/api/orders/" + orderId + "/pay")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidAt").isNotEmpty());

        mockMvc.perform(get("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.games", hasSize(2)));

        // Re-paying or cancelling already paid order returns 409 Conflict
        mockMvc.perform(post("/api/orders/" + orderId + "/pay")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isConflict());

        // Admin cannot delete purchased game or developer with games
        mockMvc.perform(delete("/api/games/" + gameAlpha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/developers/" + developer.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Other user creates an order and cancels it -> game remains deletable afterwards
        mockMvc.perform(post("/api/cart/items/" + gameZeta.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isCreated());
        MvcResult cancelledOrderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isCreated())
                .andReturn();
        long cancelledOrderId = objectMapper.readTree(
                cancelledOrderResult.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/orders/" + cancelledOrderId + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void shouldRollbackDeveloperBundleOnFailureAndPreserveCancelledOrderHistory() throws Exception {
        String adminToken = loginAndGetToken("admin", "AdminPass123!");
        String buyerToken = registerAndGetToken("cancel_buyer", "StrongPass123!");
        long initialDeveloperCount = developerRepository.count();

        mockMvc.perform(post("/api/developers/with-games")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "developer": {
                                    "name": "Rollback Studio",
                                    "country": "Poland",
                                    "foundedDate": "2020-01-01"
                                  },
                                  "games": [
                                    {
                                      "title": "Broken Bundle Game",
                                      "price": 29.99,
                                      "releaseDate": "2024-01-01",
                                      "description": "Should roll back",
                                      "publisherId": 999999,
                                      "categoryIds": [1]
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(initialDeveloperCount, developerRepository.count());

        mockMvc.perform(post("/api/cart/items/" + gameAlpha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isCreated());
        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString())
                .get("id").asLong();
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + buyerToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/games/" + gameAlpha.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        List<Order> savedOrders = orderRepository.findAllWithItems();
        assertEquals(1, savedOrders.size());
        assertEquals("Alpha Protocol", savedOrders.get(0).getItems().get(0).getGameTitle());
        assertNull(savedOrders.get(0).getItems().get(0).getGame());
    }

    private String registerAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"username":"%s","password":"%s"}
                                """, username, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"username":"%s","password":"%s"}
                                """, username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
