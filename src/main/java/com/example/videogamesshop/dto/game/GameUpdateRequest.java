package com.example.videogamesshop.dto.game;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
@Schema(description = "Request body for partially updating a game")
public class GameUpdateRequest {
    @Schema(description = "Game title", example = "The Witcher 3: Wild Hunt")
    @Pattern(regexp = ".*\\S.*", message = "Title must not be blank")
    @Size(max = 255, message = "Title must be at most 255 characters")
    private String title;

    @Schema(description = "Game price", example = "39.99")
    @DecimalMin(value = "0.00", inclusive = true,
            message = "Price must be greater than or equal to 0")
    @Digits(integer = 10, fraction = 2, message = "Price must have at most 10 integer and 2 fractional digits")
    private BigDecimal price;

    @Schema(description = "Release date", example = "2015-05-19")
    private LocalDate releaseDate;

    @Schema(description = "Game description", example = "Updated game description")
    @Pattern(regexp = ".*\\S.*", message = "Description must not be blank")
    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    @Schema(description = "Developer identifier", example = "1")
    @Positive(message = "Developer ID must be positive")
    private Long developerId;

    @Schema(description = "Publisher identifier", example = "2")
    @Positive(message = "Publisher ID must be positive")
    private Long publisherId;

    @ArraySchema(arraySchema = @Schema(description = "Category identifiers"))
    @Size(min = 1, message = "At least one category ID is required")
    private List<@NotNull(message = "Category ID must not be null")
            @Positive(message = "Category ID must be positive") Long> categoryIds;
}
