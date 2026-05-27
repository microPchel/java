package com.example.roombooking.mapper;

import com.example.roombooking.dto.RoomDto;
import com.example.roombooking.entity.Room;
import org.springframework.stereotype.Component;

@Component
public class RoomMapper {

    public RoomDto toDto(Room r) {
        return new RoomDto(r.getId(), r.getName(), r.getDescription(), r.getCapacity(), r.getLocation(), r.getStatus());
    }

    public void update(Room r, RoomDto d) {
        r.setName(d.name());
        r.setDescription(d.description());
        r.setCapacity(d.capacity());
        r.setLocation(d.location());
        r.setStatus(d.status());
    }

    public Room toEntity(RoomDto d) {
        return Room.builder()
                .name(d.name())
                .description(d.description())
                .capacity(d.capacity())
                .location(d.location())
                .status(d.status())
                .build();
    }
}