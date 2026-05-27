package com.example.roombooking.mapper;

import com.example.roombooking.dto.EquipmentDto;
import com.example.roombooking.entity.Equipment;
import org.springframework.stereotype.Component;

@Component
public class EquipmentMapper {

    public EquipmentDto toDto(Equipment e) {
        return new EquipmentDto(e.getId(), e.getName(), e.getDescription());
    }

    public Equipment toEntity(EquipmentDto d) {
        return Equipment.builder()
                .name(d.name())
                .description(d.description())
                .build();
    }

    public void update(Equipment e, EquipmentDto d) {
        e.setName(d.name());
        e.setDescription(d.description());
    }
}