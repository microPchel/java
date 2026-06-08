package com.example.roombooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AssignEquipmentRequest(
        @NotNull Long roomId,
        @NotNull Long equipmentId,
        @NotNull @Min(1) Integer quantity
) {
}
