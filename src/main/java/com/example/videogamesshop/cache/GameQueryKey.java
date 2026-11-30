package com.example.videogamesshop.cache;

import java.util.List;
import org.springframework.data.domain.Pageable;

public record GameQueryKey(
        List<Long> categoryIds,
        List<Long> excludedGameIds,
        Long publisherId,
        String title,
        int page,
        int size,
        String sort
) {

    public static GameQueryKey of(List<Long> categoryIds,
                                  List<Long> excludedGameIds,
                                  Long publisherId,
                                  String title,
                                  Pageable pageable) {
        List<Long> normalizedCategories = categoryIds != null && !categoryIds.isEmpty()
                ? categoryIds.stream().sorted().toList()
                : List.of();
        List<Long> normalizedExcluded = excludedGameIds != null && !excludedGameIds.isEmpty()
                ? excludedGameIds.stream().sorted().toList()
                : List.of();
        String normalizedTitle = title != null && !title.isBlank()
                ? title.trim().toLowerCase()
                : "";
        return new GameQueryKey(
                normalizedCategories,
                normalizedExcluded,
                publisherId,
                normalizedTitle,
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort().toString()
        );
    }
}
