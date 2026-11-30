package com.example.videogamesshop.service;

import com.example.videogamesshop.entity.CartItem;
import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.entity.Developer;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.OrderItem;
import com.example.videogamesshop.entity.OrderStatus;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import com.example.videogamesshop.repository.CartRepository;
import com.example.videogamesshop.repository.CategoryRepository;
import com.example.videogamesshop.repository.DeveloperRepository;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.OrderRepository;
import com.example.videogamesshop.repository.PublisherRepository;
import com.example.videogamesshop.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements ApplicationRunner {

    private final DeveloperRepository developerRepository;
    private final PublisherRepository publisherRepository;
    private final CategoryRepository categoryRepository;
    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-data:false}")
    private boolean demoSeedEnabled;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!demoSeedEnabled || gameRepository.count() > 0) {
            return;
        }

        Developer cdpr = saveDeveloper("CD Projekt Red", "Poland", LocalDate.of(1994, 5, 1));
        Developer larian = saveDeveloper("Larian Studios", "Belgium", LocalDate.of(1996, 10, 1));
        Developer fromSoft = saveDeveloper("FromSoftware", "Japan", LocalDate.of(1986, 11, 1));
        Developer supergiant = saveDeveloper("Supergiant Games", "United States", LocalDate.of(2009, 9, 1));
        Developer valve = saveDeveloper("Valve", "United States", LocalDate.of(1996, 8, 24));

        Publisher cdProjekt = savePublisher("CD Projekt", "Poland", LocalDate.of(1994, 5, 1));
        Publisher bandai = savePublisher("Bandai Namco Entertainment", "Japan", LocalDate.of(1955, 6, 1));
        Publisher supergiantPub = savePublisher("Supergiant Publishing", "United States", LocalDate.of(2009, 9, 1));
        Publisher valvePub = savePublisher("Valve Corporation", "United States", LocalDate.of(1996, 8, 24));

        Category rpg = saveCategory("RPG");
        Category action = saveCategory("Action");
        Category openWorld = saveCategory("Open World");
        Category storyRich = saveCategory("Story Rich");
        Category roguelike = saveCategory("Roguelike");
        Category indie = saveCategory("Indie");
        Category puzzle = saveCategory("Puzzle");

        Game witcher3 = saveGame(
                "The Witcher 3: Wild Hunt", "39.99", LocalDate.of(2015, 5, 19),
                "Story-driven open world RPG about Geralt of Rivia.",
                cdpr, cdProjekt, Set.of(rpg, openWorld, storyRich));
        saveGame(
                "Cyberpunk 2077", "49.99", LocalDate.of(2020, 12, 10),
                "Futuristic action RPG set in Night City.",
                cdpr, cdProjekt, Set.of(rpg, action, openWorld, storyRich));
        saveGame(
                "Baldur's Gate 3", "59.99", LocalDate.of(2023, 8, 3),
                "Party-based RPG inspired by Dungeons and Dragons.",
                larian, bandai, Set.of(rpg, storyRich));
        saveGame(
                "Elden Ring", "59.99", LocalDate.of(2022, 2, 25),
                "Open world fantasy action RPG in the Lands Between.",
                fromSoft, bandai, Set.of(rpg, action, openWorld));
        Game hades = saveGame(
                "Hades", "24.99", LocalDate.of(2020, 9, 17),
                "Roguelike action RPG about escaping the underworld.",
                supergiant, supergiantPub, Set.of(rpg, action, roguelike, indie));
        Game portal2 = saveGame(
                "Portal 2", "9.99", LocalDate.of(2011, 4, 18),
                "Puzzle adventure about portals, test chambers, and sharp humor.",
                valve, valvePub, Set.of(puzzle, storyRich));

        User demoUser = createUserIfAbsent("player_one", "PlayerPass123!");
        createUserIfAbsent("demo_buyer", "PlayerPass123!");

        if (demoUser.getGames().isEmpty()) {
            Instant now = Instant.now();
            com.example.videogamesshop.entity.Order initialOrder =
                    new com.example.videogamesshop.entity.Order();
            initialOrder.setUser(demoUser);
            initialOrder.setStatus(OrderStatus.PAID);
            initialOrder.setCreatedAt(now);
            initialOrder.setPaidAt(now);
            BigDecimal total = BigDecimal.ZERO;
            for (Game purchased : List.of(witcher3, hades)) {
                OrderItem item = new OrderItem();
                item.setGame(purchased);
                item.setGameTitle(purchased.getTitle());
                item.setUnitPrice(purchased.getPrice());
                initialOrder.addItem(item);
                demoUser.addGame(purchased);
                total = total.add(purchased.getPrice());
            }
            initialOrder.setTotalAmount(total);
            orderRepository.save(initialOrder);
        }

        if (!cartRepository.existsByUserIdAndGameId(demoUser.getId(), portal2.getId())) {
            CartItem cartItem = new CartItem();
            cartItem.setUser(demoUser);
            cartItem.setGame(portal2);
            cartItem.setAddedAt(Instant.now());
            cartRepository.save(cartItem);
        }

        log.info("Seeded demo catalog data and sample users");
    }

    private Developer saveDeveloper(String name, String country, LocalDate foundedDate) {
        Developer developer = new Developer();
        developer.setName(name);
        developer.setCountry(country);
        developer.setFoundedDate(foundedDate);
        return developerRepository.save(developer);
    }

    private Publisher savePublisher(String name, String country, LocalDate foundedDate) {
        Publisher publisher = new Publisher();
        publisher.setName(name);
        publisher.setCountry(country);
        publisher.setFoundedDate(foundedDate);
        return publisherRepository.save(publisher);
    }

    private Category saveCategory(String name) {
        Category category = new Category();
        category.setName(name);
        return categoryRepository.save(category);
    }

    private Game saveGame(String title,
                          String price,
                          LocalDate releaseDate,
                          String description,
                          Developer developer,
                          Publisher publisher,
                          Set<Category> categories) {
        Game game = new Game();
        game.setTitle(title);
        game.setPrice(new BigDecimal(price));
        game.setReleaseDate(releaseDate);
        game.setDescription(description);
        game.setDeveloper(developer);
        game.setPublisher(publisher);
        game.setCategories(categories);
        return gameRepository.save(game);
    }

    private User createUserIfAbsent(String username, String rawPassword) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            User user = new User();
            user.setUsername(username);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setRole(UserRole.USER);
            return userRepository.save(user);
        });
    }
}
