package com.example.roombooking.controller;

import com.example.roombooking.dto.RoomDto;
import com.example.roombooking.enums.RoomStatus;
import com.example.roombooking.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService service;

    @Operation(summary = "Create room")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public RoomDto create(@Valid @RequestBody RoomDto d) {
        return service.create(d);
    }

    @GetMapping("/{id}")
    public RoomDto get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping
    public Page<RoomDto> search(@RequestParam(required = false) RoomStatus status,
                                @RequestParam(required = false) Integer minCapacity,
                                @RequestParam(required = false) String location,
                                @ParameterObject Pageable p) {
        return service.search(status, minCapacity, location, p);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoomDto update(@PathVariable Long id,
                          @Valid @RequestBody RoomDto d) {
        return service.update(id, d);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}