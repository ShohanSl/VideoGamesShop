package com.example.videogamesshop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.videogamesshop.dto.publisher.PublisherCreateRequest;
import com.example.videogamesshop.dto.publisher.PublisherFullResponse;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.DuplicateResourceException;
import com.example.videogamesshop.exception.PublisherNotFoundException;
import com.example.videogamesshop.mapper.PublisherMapper;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.PublisherRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PublisherServiceTest {

    @Mock
    private PublisherRepository publisherRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private PublisherMapper publisherMapper;

    @InjectMocks
    private PublisherService publisherService;

    @Test
    void shouldReturnAllPublishers() {
        Publisher publisher = new Publisher();
        publisher.setId(1L);
        PublisherFullResponse response = new PublisherFullResponse();
        response.setId(1L);
        response.setName("EA");
        when(publisherRepository.findAll()).thenReturn(List.of(publisher));
        when(publisherMapper.toFullResponse(publisher)).thenReturn(response);

        List<PublisherFullResponse> result = publisherService.getAllPublishers();

        assertEquals(1, result.size());
        assertEquals("EA", result.get(0).getName());
    }

    @Test
    void shouldReturnPublisherById() {
        Publisher publisher = new Publisher();
        publisher.setId(11L);
        PublisherFullResponse response = new PublisherFullResponse();
        response.setId(11L);
        response.setName("Sega");
        when(publisherRepository.findById(11L)).thenReturn(Optional.of(publisher));
        when(publisherMapper.toFullResponse(publisher)).thenReturn(response);

        PublisherFullResponse result = publisherService.getPublisherById(11L);

        assertEquals(11L, result.getId());
        assertEquals("Sega", result.getName());
    }

    @Test
    void shouldThrowWhenPublisherNotFoundById() {
        when(publisherRepository.findById(12L)).thenReturn(Optional.empty());

        assertThrows(PublisherNotFoundException.class,
                () -> publisherService.getPublisherById(12L));
    }

    @Test
    void shouldCreatePublisher() {
        PublisherCreateRequest request = new PublisherCreateRequest();
        request.setName("Bethesda");
        request.setCountry("USA");
        request.setFoundedDate(LocalDate.of(1986, 6, 28));

        Publisher mapped = new Publisher();
        Publisher saved = new Publisher();
        saved.setId(1L);
        PublisherFullResponse response = new PublisherFullResponse();
        response.setId(1L);
        response.setName("Bethesda");

        when(publisherRepository.existsByNameIgnoreCase("Bethesda")).thenReturn(false);
        when(publisherMapper.toEntity(request)).thenReturn(mapped);
        when(publisherRepository.save(mapped)).thenReturn(saved);
        when(publisherMapper.toFullResponse(saved)).thenReturn(response);

        PublisherFullResponse result = publisherService.createPublisher(request);

        assertEquals(1L, result.getId());
        assertEquals("Bethesda", result.getName());
    }

    @Test
    void shouldRejectDuplicatePublisherOnCreate() {
        PublisherCreateRequest request = new PublisherCreateRequest();
        request.setName("Bethesda");
        when(publisherRepository.existsByNameIgnoreCase("Bethesda")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> publisherService.createPublisher(request));
    }

    @Test
    void shouldUpdatePublisher() {
        Publisher publisher = new Publisher();
        publisher.setId(1L);
        publisher.setName("Old");

        PublisherCreateRequest request = new PublisherCreateRequest();
        request.setName("New Name");
        request.setCountry("USA");
        request.setFoundedDate(LocalDate.of(2000, 1, 1));

        PublisherFullResponse response = new PublisherFullResponse();
        response.setId(1L);
        response.setName("New Name");
        response.setCountry("USA");

        when(publisherRepository.findById(1L)).thenReturn(Optional.of(publisher));
        when(publisherRepository.existsByNameIgnoreCase("New Name")).thenReturn(false);
        when(publisherMapper.toFullResponse(publisher)).thenReturn(response);

        PublisherFullResponse result = publisherService.updatePublisher(1L, request);

        verify(publisherMapper).updateEntity(publisher, request);
        assertEquals("New Name", result.getName());
        assertEquals("USA", result.getCountry());
    }

    @Test
    void shouldThrowWhenUpdatingMissingPublisher() {
        PublisherCreateRequest request = new PublisherCreateRequest();
        request.setName("Missing");
        when(publisherRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(PublisherNotFoundException.class,
                () -> publisherService.updatePublisher(100L, request));
    }

    @Test
    void shouldThrowWhenDeletingMissingPublisher() {
        when(publisherRepository.existsById(10L)).thenReturn(false);

        assertThrows(PublisherNotFoundException.class,
                () -> publisherService.deletePublisher(10L));
    }

    @Test
    void shouldDeletePublisherWithoutGames() {
        when(publisherRepository.existsById(2L)).thenReturn(true);
        when(gameRepository.existsByPublisherId(2L)).thenReturn(false);

        publisherService.deletePublisher(2L);

        verify(publisherRepository).deleteById(2L);
    }

    @Test
    void shouldRejectDeletingPublisherWithAssignedGames() {
        when(publisherRepository.existsById(2L)).thenReturn(true);
        when(gameRepository.existsByPublisherId(2L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> publisherService.deletePublisher(2L));
    }
}
