package com.seatlock.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String title,
        String description,
        LocalDateTime startTime,
        BigDecimal basePrice,
        Long venueId,
        String venueName,
        String city
) {}