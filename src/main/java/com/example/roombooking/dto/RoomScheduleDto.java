package com.example.roombooking.dto;

import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record RoomScheduleDto(
        Long id,
        @NotNull Long roomId,
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime availableFrom,
        @NotNull LocalTime availableTo
) {
}
