package com.example.roombooking.controller;

import com.example.roombooking.dto.RoomScheduleDto;
import com.example.roombooking.service.RoomScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/room-schedules")
@RequiredArgsConstructor
public class RoomScheduleController {
    private final RoomScheduleService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public RoomScheduleDto create(@Valid @RequestBody RoomScheduleDto dto) {
        return service.create(dto);
    }

    @GetMapping("/{id}")
    public RoomScheduleDto get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping
    public Page<RoomScheduleDto> list(Pageable pageable) {
        return service.list(pageable);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoomScheduleDto update(@PathVariable Long id, @Valid @RequestBody RoomScheduleDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
