package com.seatlock.backend.controller;

import com.seatlock.backend.dto.CreateEventRequest;
import com.seatlock.backend.dto.EventResponse;
import com.seatlock.backend.entity.ShowSeat;
import com.seatlock.backend.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(@Valid @RequestBody CreateEventRequest request) {
        return eventService.createEventWithSeats(request);
    }

    @GetMapping
    public Page<EventResponse> getEventsByCity(@RequestParam String city, Pageable pageable) {
        return eventService.getEventsByCity(city, pageable);
    }

    @GetMapping("/{eventId}/seats")
    public List<ShowSeat> getSeats(@PathVariable Long eventId) {
        return eventService.getSeatsForEvent(eventId);
    }
}