package com.seatlock.backend.controller;

import com.seatlock.backend.service.SeatLockService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/events/{eventId}/seats/{seatId}/lock")
@RequiredArgsConstructor
public class SeatLockController {

    private final SeatLockService seatLockService;

    @PostMapping
    public ResponseEntity<?> lockSeat(
            @PathVariable Long eventId,
            @PathVariable Long seatId,
            @RequestParam Long userId) {
        boolean locked = seatLockService.tryLockSeat(eventId, seatId, userId);
        if (!locked) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Seat is already locked by another user"));
        }
        return ResponseEntity.ok(Map.of(
                "message", "Seat locked successfully",
                "expiresInSeconds", seatLockService.getRemainingLockSeconds(eventId, seatId)
        ));
    }

    @DeleteMapping
    public ResponseEntity<?> unlockSeat(
            @PathVariable Long eventId,
            @PathVariable Long seatId,
            @RequestParam Long userId) {
        seatLockService.unlockSeat(eventId, seatId, userId);
        return ResponseEntity.ok(Map.of("message", "Unlock processed"));
    }
}