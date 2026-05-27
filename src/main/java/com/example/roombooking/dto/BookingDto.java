package com.example.roombooking.dto;

import com.example.roombooking.enums.BookingStatus;

import java.time.LocalDateTime;

public record BookingDto(
        Long id,
        Long roomId,
        Long userId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BookingStatus status,
        String comment
) {
}