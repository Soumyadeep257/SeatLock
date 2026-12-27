package com.seatlock.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class SeatLockService {

    private static final Duration LOCK_TTL = Duration.ofMinutes(5);
    private final StringRedisTemplate redisTemplate;

    private String buildKey(Long eventId, Long seatId) {
        return "seat_lock:" + eventId + ":" + seatId;
    }

    public boolean tryLockSeat(Long eventId, Long seatId, Long userId) {
        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(buildKey(eventId, seatId), userId.toString(), LOCK_TTL);
        return Boolean.TRUE.equals(locked);
    }

    public void unlockSeat(Long eventId, Long seatId, Long userId) {
        String key = buildKey(eventId, seatId);
        String currentHolder = redisTemplate.opsForValue().get(key);
        if (userId.toString().equals(currentHolder)) {
            redisTemplate.delete(key);
        }
    }

    public boolean isLockedByUser(Long eventId, Long seatId, Long userId) {
        String currentHolder = redisTemplate.opsForValue().get(buildKey(eventId, seatId));
        return userId.toString().equals(currentHolder);
    }

    public Long getRemainingLockSeconds(Long eventId, Long seatId) {
        return redisTemplate.getExpire(buildKey(eventId, seatId));
    }
}