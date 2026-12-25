package com.seatlock.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateVenueRequest(
        @NotBlank String name,
        @NotBlank String city,
        @NotNull @Min(1) Integer totalCapacity
) {}