package com.example.roombooking.service;

import com.example.roombooking.dto.CreateBookingRequest;
import com.example.roombooking.entity.Booking;
import com.example.roombooking.entity.Room;
import com.example.roombooking.entity.User;
import com.example.roombooking.enums.BookingStatus;
import com.example.roombooking.enums.Role;
import com.example.roombooking.enums.RoomStatus;
import com.example.roombooking.event.BookingCreatedEvent;
import com.example.roombooking.exception.ConflictException;
import com.example.roombooking.repository.BookingRepository;
import com.example.roombooking.repository.EquipmentRepository;
import com.example.roombooking.repository.NotificationRepository;
import com.example.roombooking.repository.RoomBlockRepository;
import com.example.roombooking.repository.RoomEquipmentRepository;
import com.example.roombooking.repository.RoomRepository;
import com.example.roombooking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock BookingRepository bookings;
    @Mock RoomRepository rooms;
    @Mock UserRepository users;
    @Mock RoomBlockRepository blocks;
    @Mock NotificationRepository notifications;
    @Mock EquipmentRepository equipment;
    @Mock RoomEquipmentRepository roomEquipment;
    @Mock ApplicationEventPublisher events;

    @InjectMocks BookingService service;

    @Test
    void createBookingSavesBookingNotificationAndPublishesEvent() {
        var start = LocalDateTime.now().plusDays(3).withNano(0);
        var end = start.plusHours(1);
        var room = Room.builder().id(1L).status(RoomStatus.AVAILABLE).build();
        var user = User.builder().id(2L).email("user@example.com").role(Role.USER).build();

        when(rooms.lockById(1L)).thenReturn(Optional.of(room));
        when(users.findById(2L)).thenReturn(Optional.of(user));
        when(bookings.existsOverlapping(eq(1L), eq(start), eq(end), anyList())).thenReturn(false);
        when(blocks.existsOverlapping(1L, start, end)).thenReturn(false);
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(10L);
            return booking;
        });

        var dto = service.createBooking(new CreateBookingRequest(1L, 2L, start, end, "team meeting"));

        assertEquals(10L, dto.id());
        assertEquals(BookingStatus.PENDING, dto.status());
        verify(notifications).save(any());
        var eventCaptor = ArgumentCaptor.forClass(BookingCreatedEvent.class);
        verify(events).publishEvent(eventCaptor.capture());
        assertEquals(10L, eventCaptor.getValue().bookingId());
    }

    @Test
    void createBookingThrowsConflictWhenRoomBusy() {
        var start = LocalDateTime.now().plusDays(3).withNano(0);
        var end = start.plusHours(1);
        var room = Room.builder().id(1L).status(RoomStatus.AVAILABLE).build();
        var user = User.builder().id(2L).email("user@example.com").role(Role.USER).build();

        when(rooms.lockById(1L)).thenReturn(Optional.of(room));
        when(users.findById(2L)).thenReturn(Optional.of(user));
        when(bookings.existsOverlapping(eq(1L), eq(start), eq(end), anyList())).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createBooking(new CreateBookingRequest(1L, 2L, start, end, "test")));
        verify(bookings, never()).save(any());
        verify(notifications, never()).save(any());
    }
}
