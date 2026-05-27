package com.example.roombooking.dto;

import com.example.roombooking.enums.RoomStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RoomDto(
        Long id,
        @NotBlank String name,
        String description,
        @NotNull @Min(1) Integer capacity,
        @NotBlank String location,
        @NotNull RoomStatus status
) {
}