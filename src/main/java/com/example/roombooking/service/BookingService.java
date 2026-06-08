package com.example.roombooking.service;

import com.example.roombooking.dto.AssignEquipmentRequest;
import com.example.roombooking.dto.BlockRoomRequest;
import com.example.roombooking.dto.BookingDto;
import com.example.roombooking.dto.CancelBookingRequest;
import com.example.roombooking.dto.CreateBookingRequest;
import com.example.roombooking.dto.RescheduleBookingRequest;
import com.example.roombooking.entity.Booking;
import com.example.roombooking.entity.Equipment;
import com.example.roombooking.entity.Notification;
import com.example.roombooking.entity.Room;
import com.example.roombooking.entity.RoomBlock;
import com.example.roombooking.entity.RoomEquipment;
import com.example.roombooking.entity.User;
import com.example.roombooking.enums.BookingStatus;
import com.example.roombooking.enums.NotificationType;
import com.example.roombooking.enums.RoomStatus;
import com.example.roombooking.event.BookingCancelledEvent;
import com.example.roombooking.event.BookingCreatedEvent;
import com.example.roombooking.exception.ConflictException;
import com.example.roombooking.exception.NotFoundException;
import com.example.roombooking.repository.BookingRepository;
import com.example.roombooking.repository.EquipmentRepository;
import com.example.roombooking.repository.NotificationRepository;
import com.example.roombooking.repository.RoomBlockRepository;
import com.example.roombooking.repository.RoomEquipmentRepository;
import com.example.roombooking.repository.RoomRepository;
import com.example.roombooking.repository.UserRepository;
import com.example.roombooking.util.SafePageableFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {
    private static final List<BookingStatus> ACTIVE = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
    private static final Set<String> BOOKING_SORT_FIELDS = Set.of("id", "room.id", "user.id", "startTime", "endTime", "status", "createdAt");

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final RoomBlockRepository blocks;
    private final NotificationRepository notifications;
    private final EquipmentRepository equipment;
    private final RoomEquipmentRepository roomEquipment;
    private final ApplicationEventPublisher events;

    @Transactional
    public BookingDto createBooking(CreateBookingRequest request) {
        log.info("Creating booking room={} user={} start={} end={}", request.roomId(), request.userId(), request.startTime(), request.endTime());
        validateInterval(request.startTime(), request.endTime());

        Room room = rooms.lockById(request.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new ConflictException("Room is not available");
        }

        User user = users.findById(request.userId()).orElseThrow(() -> new NotFoundException("User not found"));
        ensureRoomFree(room.getId(), request.startTime(), request.endTime());

        Booking booking = bookings.save(Booking.builder()
                .room(room)
                .user(user)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .status(BookingStatus.PENDING)
                .comment(request.comment())
                .build());

        createNotification(user, booking, NotificationType.BOOKING_CREATED, "Booking created: " + booking.getId());
        events.publishEvent(new BookingCreatedEvent(booking.getId(), user.getId()));
        return toDto(booking);
    }

    @Transactional
    public BookingDto cancelBooking(Long id, CancelBookingRequest request) {
        Booking booking = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found"));
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new ConflictException("Booking cannot be cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        createNotification(booking.getUser(), booking, NotificationType.BOOKING_CANCELLED, "Booking cancelled: " + request.reason());
        events.publishEvent(new BookingCancelledEvent(booking.getId(), booking.getUser().getId()));
        return toDto(booking);
    }

    @Transactional
    public BookingDto rescheduleBooking(Long id, RescheduleBookingRequest request) {
        validateInterval(request.startTime(), request.endTime());

        Booking booking = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found"));
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new ConflictException("Booking cannot be rescheduled");
        }

        Room room = rooms.lockById(booking.getRoom().getId()).orElseThrow(() -> new NotFoundException("Room not found"));
        if (bookings.existsOverlappingExcept(room.getId(), booking.getId(), request.startTime(), request.endTime(), ACTIVE)) {
            throw new ConflictException("Room already has active booking for this time");
        }
        if (blocks.existsOverlapping(room.getId(), request.startTime(), request.endTime())) {
            throw new ConflictException("Room is blocked for this time");
        }

        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        createNotification(booking.getUser(), booking, NotificationType.BOOKING_RESCHEDULED, "Booking rescheduled");
        return toDto(booking);
    }

    @Transactional
    public BookingDto confirmBooking(Long id) {
        Booking booking = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found"));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("Only pending booking can be confirmed");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        createNotification(booking.getUser(), booking, NotificationType.BOOKING_CONFIRMED, "Booking confirmed");
        return toDto(booking);
    }

    @Transactional
    public void assignEquipment(AssignEquipmentRequest request) {
        Room room = rooms.findById(request.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
        Equipment selectedEquipment = equipment.findById(request.equipmentId()).orElseThrow(() -> new NotFoundException("Equipment not found"));
        if (roomEquipment.existsByRoomIdAndEquipmentId(request.roomId(), request.equipmentId())) {
            throw new ConflictException("Equipment already assigned to room");
        }
        roomEquipment.save(RoomEquipment.builder()
                .room(room)
                .equipment(selectedEquipment)
                .quantity(request.quantity())
                .build());
    }

    @Transactional
    public void blockRoom(BlockRoomRequest request) {
        validateInterval(request.startTime(), request.endTime());
        Room room = rooms.lockById(request.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
        if (bookings.existsOverlapping(room.getId(), request.startTime(), request.endTime(), ACTIVE)) {
            throw new ConflictException("Cannot block room with active booking");
        }
        if (blocks.existsOverlapping(room.getId(), request.startTime(), request.endTime())) {
            throw new ConflictException("Room already blocked");
        }
        blocks.save(RoomBlock.builder()
                .room(room)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .reason(request.reason())
                .build());
    }

    public Page<BookingDto> search(BookingStatus status, Long roomId, LocalDateTime from, LocalDateTime to, Pageable pageable) {
        Pageable safePageable = SafePageableFactory.create(pageable, BOOKING_SORT_FIELDS, "id");
        return bookings.search(status, roomId, from, to, safePageable).map(this::toDto);
    }

    private void validateInterval(LocalDateTime start, LocalDateTime end) {
        if (!start.isBefore(end)) {
            throw new ConflictException("Start time must be before end time");
        }
    }

    private void ensureRoomFree(Long roomId, LocalDateTime start, LocalDateTime end) {
        if (bookings.existsOverlapping(roomId, start, end, ACTIVE)) {
            throw new ConflictException("Room already has active booking for this time");
        }
        if (blocks.existsOverlapping(roomId, start, end)) {
            throw new ConflictException("Room is blocked for this time");
        }
    }

    private void createNotification(User user, Booking booking, NotificationType type, String message) {
        notifications.save(Notification.builder()
                .user(user)
                .booking(booking)
                .type(type)
                .message(message)
                .sent(false)
                .build());
    }

    private BookingDto toDto(Booking booking) {
        return new BookingDto(
                booking.getId(),
                booking.getRoom().getId(),
                booking.getUser().getId(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getStatus(),
                booking.getComment()
        );
    }
}
