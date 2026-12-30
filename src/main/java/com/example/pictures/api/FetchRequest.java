package com.example.pictures.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FetchRequest(
        @NotBlank(message = "is required (cat, dog or bear)") String animal,
        @NotNull(message = "is required")
        @Min(value = 1, message = "must be at least 1")
        @Max(value = 10, message = "must be at most 10")
        Integer count) {
}
