package com.example.videogamesshop.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.videogamesshop.entity.Category;
import com.example.videogamesshop.entity.Developer;
import com.example.videogamesshop.entity.Game;
import com.example.videogamesshop.entity.Publisher;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class GameRepositoryIntegrationTest {

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private PublisherRepository publisherRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category rpg;
    private Category indie;
    private Publisher publisherA;
    private Game hades;

    @BeforeEach
    void setUp() {
        gameRepository.deleteAll();
        categoryRepository.deleteAll();
        publisherRepository.deleteAll();
        developerRepository.deleteAll();

        Developer dev = new Developer();
        dev.setName("Supergiant");
        dev.setCountry("US");
        dev.setFoundedDate(LocalDate.of(2009, 9, 1));
        dev = developerRepository.save(dev);

        publisherA = new Publisher();
        publisherA.setName("Publisher A");
        publisherA.setCountry("US");
        publisherA.setFoundedDate(LocalDate.of(2010, 1, 1));
        publisherA = publisherRepository.save(publisherA);

        Publisher publisherB = new Publisher();
        publisherB.setName("Publisher B");
        publisherB.setCountry("PL");
        publisherB.setFoundedDate(LocalDate.of(2000, 1, 1));
        publisherB = publisherRepository.save(publisherB);

        rpg = new Category();
        rpg.setName("RPG");
        rpg = categoryRepository.save(rpg);

        indie = new Category();
        indie.setName("Indie");
        indie = categoryRepository.save(indie);

        hades = new Game();
        hades.setTitle("Hades");
        hades.setPrice(new BigDecimal("24.99"));
        hades.setReleaseDate(LocalDate.of(2020, 9, 17));
        hades.setDescription("Roguelike RPG");
        hades.setDeveloper(dev);
        hades.setPublisher(publisherA);
        hades.setCategories(Set.of(rpg, indie));
        hades = gameRepository.save(hades);

        Game witcher = new Game();
        witcher.setTitle("The Witcher 3");
        witcher.setPrice(new BigDecimal("39.99"));
        witcher.setReleaseDate(LocalDate.of(2015, 5, 19));
        witcher.setDescription("Open world RPG");
        witcher.setDeveloper(dev);
        witcher.setPublisher(publisherB);
        witcher.setCategories(Set.of(rpg));
        gameRepository.save(witcher);

        Game bastion = new Game();
        bastion.setTitle("Bastion");
        bastion.setPrice(new BigDecimal("14.99"));
        bastion.setReleaseDate(LocalDate.of(2011, 7, 20));
        bastion.setDescription("Action RPG");
        bastion.setDeveloper(dev);
        bastion.setPublisher(publisherA);
        bastion.setCategories(Set.of(indie));
        gameRepository.save(bastion);
    }

    @Test
    void shouldPreserveSortOrderInFindAllWithDetails() {
        Page<Game> page = gameRepository.findAllWithDetails(
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "title")));

        assertEquals(List.of("The Witcher 3", "Hades", "Bastion"),
                page.getContent().stream().map(Game::getTitle).toList());
    }

    @Test
    void shouldMatchAllSelectedCategoriesAndFilters() {
        Page<Game> bothCategories = gameRepository.findByCategoriesWithDetails(
                List.of(rpg.getId(), indie.getId()),
                PageRequest.of(0, 10, Sort.by("title")));

        assertEquals(1, bothCategories.getTotalElements());
        assertEquals("Hades", bothCategories.getContent().get(0).getTitle());

        Page<Game> filtered = gameRepository.findByFiltersWithDetails(
                List.of(indie.getId()),
                List.of(hades.getId()),
                publisherA.getId(),
                "bas",
                PageRequest.of(0, 10, Sort.by("title"))
        );

        assertEquals(1, filtered.getTotalElements());
        assertEquals("Bastion", filtered.getContent().get(0).getTitle());
    }
}
