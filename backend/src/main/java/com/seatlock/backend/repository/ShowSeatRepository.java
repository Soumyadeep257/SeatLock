package com.seatlock.backend.repository;

import com.seatlock.backend.entity.ShowSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {
    List<ShowSeat> findByEventIdOrderBySeatNumberAsc(Long eventId);
}