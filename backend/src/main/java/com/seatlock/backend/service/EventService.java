package com.seatlock.backend.service;

import com.seatlock.backend.dto.CreateEventRequest;
import com.seatlock.backend.dto.EventResponse;
import com.seatlock.backend.entity.*;
import com.seatlock.backend.repository.EventRepository;
import com.seatlock.backend.repository.ShowSeatRepository;
import com.seatlock.backend.repository.VenueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final ShowSeatRepository showSeatRepository;

    @Transactional
    public EventResponse createEventWithSeats(CreateEventRequest request) {
        Venue venue = venueRepository.findById(request.venueId())
                .orElseThrow(() -> new IllegalArgumentException("Venue not found: " + request.venueId()));

        Event event = Event.builder()
                .title(request.title())
                .description(request.description())
                .startTime(request.startTime())
                .basePrice(request.basePrice())
                .venue(venue)
                .build();

        Event savedEvent = eventRepository.save(event);

        int vipRowCount = request.vipRows() != null ? request.vipRows() : 0;
        List<ShowSeat> seats = new ArrayList<>();

        for (int r = 0; r < request.rows(); r++) {
            char rowChar = (char) ('A' + r);
            boolean isVip = r < vipRowCount;
            SeatTier tier = isVip ? SeatTier.VIP : SeatTier.REGULAR;
            BigDecimal price = isVip
                    ? request.basePrice().multiply(BigDecimal.valueOf(1.5))
                    : request.basePrice();

            for (int c = 1; c <= request.seatsPerRow(); c++) {
                seats.add(ShowSeat.builder()
                        .seatNumber(rowChar + String.valueOf(c))
                        .tier(tier)
                        .status(SeatStatus.AVAILABLE)
                        .price(price)
                        .event(savedEvent)
                        .build());
            }
        }

        showSeatRepository.saveAll(seats);
        return toResponse(savedEvent);
    }

    @Transactional(readOnly = true)
    public Page<EventResponse> getEventsByCity(String city, Pageable pageable) {
        return eventRepository.findByVenueCityIgnoreCase(city, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<ShowSeat> getSeatsForEvent(Long eventId) {
        return showSeatRepository.findByEventIdOrderBySeatNumberAsc(eventId);
    }

    private EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getStartTime(),
                event.getBasePrice(),
                event.getVenue().getId(),
                event.getVenue().getName(),
                event.getVenue().getCity()
        );
    }
}