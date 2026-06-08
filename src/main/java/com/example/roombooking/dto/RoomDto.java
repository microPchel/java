package com.example.roombooking.dto;

import com.example.roombooking.enums.RoomStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoomDto(
        Long id,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 1000) String description,
        @NotNull @Min(1) Integer capacity,
        @NotBlank @Size(max = 120) String location,
        @NotNull RoomStatus status
) {
}
