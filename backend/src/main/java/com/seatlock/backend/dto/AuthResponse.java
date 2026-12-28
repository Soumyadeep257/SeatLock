package com.seatlock.backend.dto;

public record AuthResponse(
        String token,
        Long userId,
        String email,
        String role
) {}