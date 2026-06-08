package com.example.roombooking.service;

import com.example.roombooking.dto.RoomScheduleDto;
import com.example.roombooking.entity.RoomSchedule;
import com.example.roombooking.exception.ConflictException;
import com.example.roombooking.exception.NotFoundException;
import com.example.roombooking.repository.RoomRepository;
import com.example.roombooking.repository.RoomScheduleRepository;
import com.example.roombooking.util.SafePageableFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class RoomScheduleService {
    private static final Set<String> SCHEDULE_SORT_FIELDS = Set.of("id", "dayOfWeek", "availableFrom", "availableTo");

    private final RoomScheduleRepository repo;
    private final RoomRepository rooms;

    private RoomScheduleDto dto(RoomSchedule schedule) {
        return new RoomScheduleDto(
                schedule.getId(),
                schedule.getRoom().getId(),
                schedule.getDayOfWeek(),
                schedule.getAvailableFrom(),
                schedule.getAvailableTo()
        );
    }

    @Transactional
    public RoomScheduleDto create(RoomScheduleDto dto) {
        validateInterval(dto);
        var room = rooms.findById(dto.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
        var schedule = RoomSchedule.builder()
                .room(room)
                .dayOfWeek(dto.dayOfWeek())
                .availableFrom(dto.availableFrom())
                .availableTo(dto.availableTo())
                .build();
        return dto(repo.save(schedule));
    }

    public RoomScheduleDto get(Long id) {
        return dto(repo.findById(id).orElseThrow(() -> new NotFoundException("Schedule not found")));
    }

    public Page<RoomScheduleDto> list(Pageable pageable) {
        Pageable safePageable = SafePageableFactory.create(pageable, SCHEDULE_SORT_FIELDS, "id");
        return repo.findAll(safePageable).map(this::dto);
    }

    @Transactional
    public RoomScheduleDto update(Long id, RoomScheduleDto dto) {
        validateInterval(dto);
        var schedule = repo.findById(id).orElseThrow(() -> new NotFoundException("Schedule not found"));
        var room = rooms.findById(dto.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
        schedule.setRoom(room);
        schedule.setDayOfWeek(dto.dayOfWeek());
        schedule.setAvailableFrom(dto.availableFrom());
        schedule.setAvailableTo(dto.availableTo());
        return dto(schedule);
    }

    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new NotFoundException("Schedule not found");
        }
        repo.deleteById(id);
    }

    private void validateInterval(RoomScheduleDto dto) {
        if (!dto.availableFrom().isBefore(dto.availableTo())) {
            throw new ConflictException("availableFrom must be before availableTo");
        }
    }
}
