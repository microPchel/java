package com.example.roombooking.controller;

import com.example.roombooking.dto.AssignEquipmentRequest;
import com.example.roombooking.dto.BlockRoomRequest;
import com.example.roombooking.dto.BookingDto;
import com.example.roombooking.dto.CancelBookingRequest;
import com.example.roombooking.dto.CreateBookingRequest;
import com.example.roombooking.dto.RescheduleBookingRequest;
import com.example.roombooking.enums.BookingStatus;
import com.example.roombooking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;

    @PostMapping
    public BookingDto create(@Valid @RequestBody CreateBookingRequest r) {
        return service.createBooking(r);
    }

    @GetMapping
    public Page<BookingDto> search(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            Pageable p
    ) {
        return service.search(status, roomId, from, to, p);
    }

    @PostMapping("/{id}/cancel")
    public BookingDto cancel(
            @PathVariable Long id,
            @Valid @RequestBody CancelBookingRequest r
    ) {
        return service.cancelBooking(id, r);
    }

    @PostMapping("/{id}/reschedule")
    public BookingDto reschedule(
            @PathVariable Long id,
            @Valid @RequestBody RescheduleBookingRequest r
    ) {
        return service.rescheduleBooking(id, r);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public BookingDto confirm(@PathVariable Long id) {
        return service.confirmBooking(id);
    }

    @PostMapping("/assign-equipment")
    @PreAuthorize("hasRole('ADMIN')")
    public void assign(@Valid @RequestBody AssignEquipmentRequest r) {
        service.assignEquipment(r);
    }

    @PostMapping("/block-room")
    @PreAuthorize("hasRole('ADMIN')")
    public void block(@Valid @RequestBody BlockRoomRequest r) {
        service.blockRoom(r);
    }
}