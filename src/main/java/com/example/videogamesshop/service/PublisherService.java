package com.example.videogamesshop.service;

import com.example.videogamesshop.dto.publisher.PublisherCreateRequest;
import com.example.videogamesshop.dto.publisher.PublisherFullResponse;
import com.example.videogamesshop.entity.Publisher;
import com.example.videogamesshop.exception.ConflictException;
import com.example.videogamesshop.exception.DuplicateResourceException;
import com.example.videogamesshop.exception.PublisherNotFoundException;
import com.example.videogamesshop.mapper.PublisherMapper;
import com.example.videogamesshop.repository.GameRepository;
import com.example.videogamesshop.repository.PublisherRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublisherService {

    private final PublisherRepository publisherRepository;
    private final GameRepository gameRepository;
    private final PublisherMapper publisherMapper;

    public List<PublisherFullResponse> getAllPublishers() {
        return publisherRepository.findAll().stream()
                .map(publisherMapper::toFullResponse)
                .toList();
    }

    public PublisherFullResponse getPublisherById(Long id) {
        return publisherMapper.toFullResponse(findPublisherById(id));
    }

    @Transactional
    public PublisherFullResponse createPublisher(PublisherCreateRequest request) {
        String name = request.getName().trim();
        if (publisherRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Publisher already exists: " + name);
        }
        Publisher publisher = publisherMapper.toEntity(request);
        publisher.setName(name);
        Publisher saved = publisherRepository.save(publisher);
        return publisherMapper.toFullResponse(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public PublisherFullResponse updatePublisher(Long id, PublisherCreateRequest request) {
        Publisher publisher = findPublisherById(id);
        String name = request.getName().trim();
        if (!name.equalsIgnoreCase(publisher.getName())
                && publisherRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Publisher already exists: " + name);
        }
        publisherMapper.updateEntity(publisher, request);
        publisher.setName(name);
        return publisherMapper.toFullResponse(publisher);
    }

    @Transactional
    @CacheEvict(cacheNames = "gameCatalog", allEntries = true)
    public void deletePublisher(Long id) {
        if (!publisherRepository.existsById(id)) {
            throw new PublisherNotFoundException(id);
        }
        if (gameRepository.existsByPublisherId(id)) {
            throw new ConflictException("Cannot delete publisher while games are assigned to it");
        }
        publisherRepository.deleteById(id);
    }

    private Publisher findPublisherById(Long id) {
        return publisherRepository.findById(id)
                .orElseThrow(() -> new PublisherNotFoundException(id));
    }
}
