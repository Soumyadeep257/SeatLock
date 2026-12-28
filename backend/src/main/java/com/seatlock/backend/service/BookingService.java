package com.seatlock.backend.service;

import com.seatlock.backend.dto.BookingResponse;
import com.seatlock.backend.dto.CreateBookingRequest;
import com.seatlock.backend.entity.*;
import com.seatlock.backend.repository.BookingRepository;
import com.seatlock.backend.repository.EventRepository;
import com.seatlock.backend.repository.ShowSeatRepository;
import com.seatlock.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final ShowSeatRepository showSeatRepository;
    private final SeatLockService seatLockService;

    @Transactional
    public BookingResponse createBooking(CreateBookingRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }

        Optional<Booking> existing = bookingRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + request.userId()));
        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new IllegalArgumentException("Event not found: " + request.eventId()));

        List<ShowSeat> allEventSeats = showSeatRepository.findByEventIdOrderBySeatNumberAsc(request.eventId());
        List<ShowSeat> selectedSeats = allEventSeats.stream()
                .filter(seat -> request.seatNumbers().contains(seat.getSeatNumber()))
                .toList();

        if (selectedSeats.size() != request.seatNumbers().size()) {
            throw new IllegalArgumentException("One or more requested seats do not exist for this event");
        }

        for (ShowSeat seat : selectedSeats) {
            if (!seatLockService.isLockedByUser(request.eventId(), seat.getId(), request.userId())) {
                throw new IllegalStateException("Seat " + seat.getSeatNumber() + " is not locked by you or lock expired");
            }
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (ShowSeat seat : selectedSeats) {
            if (seat.getStatus() != SeatStatus.AVAILABLE) {
                throw new IllegalStateException("Seat " + seat.getSeatNumber() + " is already booked");
            }
            seat.setStatus(SeatStatus.BOOKED);
            totalAmount = totalAmount.add(seat.getPrice());
        }

        showSeatRepository.saveAll(selectedSeats);

        Booking booking = Booking.builder()
                .user(user)
                .event(event)
                .seats(selectedSeats)
                .totalAmount(totalAmount)
                .status(BookingStatus.CONFIRMED)
                .idempotencyKey(idempotencyKey)
                .createdAt(LocalDateTime.now())
                .build();

        Booking saved = bookingRepository.save(booking);

        for (ShowSeat seat : selectedSeats) {
            seatLockService.unlockSeat(request.eventId(), seat.getId(), request.userId());
        }

        return toResponse(saved);
    }

    private BookingResponse toResponse(Booking booking) {
        List<String> seatNums = booking.getSeats().stream()
                .map(ShowSeat::getSeatNumber)
                .toList();
        return new BookingResponse(
                booking.getId(),
                booking.getEvent().getId(),
                booking.getUser().getId(),
                seatNums,
                booking.getTotalAmount(),
                booking.getStatus(),
                booking.getIdempotencyKey(),
                booking.getCreatedAt()
        );
    }
}