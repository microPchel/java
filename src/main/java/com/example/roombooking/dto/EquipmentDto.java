package com.example.roombooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipmentDto(
        Long id,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 1000) String description
) {
}
