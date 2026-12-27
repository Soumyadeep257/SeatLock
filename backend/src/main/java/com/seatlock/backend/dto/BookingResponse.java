package com.seatlock.backend.dto;

import com.seatlock.backend.entity.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long bookingId,
        Long eventId,
        Long userId,
        List<String> seatNumbers,
        BigDecimal totalAmount,
        BookingStatus status,
        String idempotencyKey,
        LocalDateTime createdAt
) {}