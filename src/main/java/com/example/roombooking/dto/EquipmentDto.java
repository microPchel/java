package com.example.roombooking.dto;

import jakarta.validation.constraints.NotBlank;

public record EquipmentDto(
        Long id,
        @NotBlank String name,
        String description
) {
}