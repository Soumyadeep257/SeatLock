package com.seatlock.backend.controller;

import com.seatlock.backend.dto.CreateVenueRequest;
import com.seatlock.backend.entity.Venue;
import com.seatlock.backend.repository.VenueRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/venues")
@RequiredArgsConstructor
public class VenueController {

    private final VenueRepository venueRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Venue createVenue(@Valid @RequestBody CreateVenueRequest request) {
        Venue venue = Venue.builder()
                .name(request.name())
                .city(request.city())
                .totalCapacity(request.totalCapacity())
                .build();
        return venueRepository.save(venue);
    }

    @GetMapping
    public List<Venue> getAllVenues() {
        return venueRepository.findAll();
    }
}