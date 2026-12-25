package com.seatlock.backend.repository;

import com.seatlock.backend.entity.Booking;
import com.seatlock.backend.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByIdempotencyKey(String idempotencyKey);
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime now);
}