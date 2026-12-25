package com.seatlock.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank String title,
        String description,
        @NotNull LocalDateTime startTime,
        @NotNull @DecimalMin("0.01") BigDecimal basePrice,
        @NotNull Long venueId,
        @NotNull @Min(1) @Max(26) Integer rows,
        @NotNull @Min(1) @Max(50) Integer seatsPerRow,
        @Min(0) Integer vipRows
) {}