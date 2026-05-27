package com.example.roombooking.service;

import com.example.roombooking.dto.RoomScheduleDto;
import com.example.roombooking.entity.RoomSchedule;
import com.example.roombooking.exception.*;
import com.example.roombooking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomScheduleService {

    private final RoomScheduleRepository repo;
    private final RoomRepository rooms;

    private RoomScheduleDto dto(RoomSchedule s) {
        return new RoomScheduleDto(s.getId(), s.getRoom().getId(), s.getDayOfWeek(), s.getAvailableFrom(), s.getAvailableTo());
    }

    @Transactional
    public RoomScheduleDto create(RoomScheduleDto d) {
        if (!d.availableFrom().isBefore(d.availableTo()))
            throw new ConflictException("availableFrom must be before availableTo");
        var room = rooms.findById(d.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
        return dto(repo.save(RoomSchedule.builder()
                .room(room)
                .dayOfWeek(d.dayOfWeek())
                .availableFrom(d.availableFrom())
                .availableTo(d.availableTo())
                .build()));
    }

    public RoomScheduleDto get(Long id) {
        return dto(repo.findById(id).orElseThrow(() -> new NotFoundException("Schedule not found")));
    }

    public Page<RoomScheduleDto> list(Pageable p) {
        return repo.findAll(p).map(this::dto);
    }

    @Transactional
    public RoomScheduleDto update(Long id, RoomScheduleDto d) {
        var s = repo.findById(id).orElseThrow(() -> new NotFoundException("Schedule not found"));
        s.setDayOfWeek(d.dayOfWeek());
        s.setAvailableFrom(d.availableFrom());
        s.setAvailableTo(d.availableTo());
        return dto(s);
    }

    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id))
            throw new NotFoundException("Schedule not found");
        repo.deleteById(id);
    }
}