package com.seatlock.backend.repository;

import com.seatlock.backend.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {

    @EntityGraph(attributePaths = {"venue"})
    Page<Event> findByVenueCityIgnoreCase(String city, Pageable pageable);
}