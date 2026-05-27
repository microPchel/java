package com.example.roombooking.service;

import com.example.roombooking.dto.*;
import com.example.roombooking.entity.*;
import com.example.roombooking.enums.*;
import com.example.roombooking.event.*;
import com.example.roombooking.exception.*;
import com.example.roombooking.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

 private final BookingRepository bookings;
 private final RoomRepository rooms;
 private final UserRepository users;
 private final RoomBlockRepository blocks;
 private final NotificationRepository notifications;
 private final EquipmentRepository equipment;
 private final RoomEquipmentRepository roomEquipment;
 private final ApplicationEventPublisher events;

 private static final List<BookingStatus> ACTIVE = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

 private BookingDto dto(Booking b) {
  return new BookingDto(b.getId(), b.getRoom().getId(), b.getUser().getId(), b.getStartTime(), b.getEndTime(), b.getStatus(), b.getComment());
 }

 private void validTime(LocalDateTime s, LocalDateTime e) {
  if (!s.isBefore(e))
   throw new ConflictException("Start time must be before end time");
 }

 private void ensureFree(Long roomId, LocalDateTime s, LocalDateTime e) {
  if (bookings.existsOverlapping(roomId, s, e, ACTIVE))
   throw new ConflictException("Room already has active booking for this time");
  if (blocks.existsOverlapping(roomId, s, e))
   throw new ConflictException("Room is blocked for this time");
 }

 @Transactional
 public BookingDto createBooking(CreateBookingRequest r) {
  log.info("Creating booking room={} user={} start={} end={}", r.roomId(), r.userId(), r.startTime(), r.endTime());
  validTime(r.startTime(), r.endTime());
  Room room = rooms.lockById(r.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
  if (room.getStatus() != RoomStatus.AVAILABLE)
   throw new ConflictException("Room is not available");
  User user = users.findById(r.userId()).orElseThrow(() -> new NotFoundException("User not found"));
  ensureFree(room.getId(), r.startTime(), r.endTime());
  Booking b = bookings.save(Booking.builder()
          .room(room)
          .user(user)
          .startTime(r.startTime())
          .endTime(r.endTime())
          .status(BookingStatus.PENDING)
          .comment(r.comment())
          .build());
  notifications.save(Notification.builder()
          .user(user)
          .booking(b)
          .type(NotificationType.BOOKING_CREATED)
          .message("Booking created: " + b.getId())
          .sent(false)
          .build());
  events.publishEvent(new BookingCreatedEvent(b.getId(), user.getId()));
  return dto(b);
 }

 @Transactional
 public BookingDto cancelBooking(Long id, CancelBookingRequest r) {
  Booking b = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found"));
  if (b.getStatus() == BookingStatus.CANCELLED || b.getStatus() == BookingStatus.COMPLETED)
   throw new ConflictException("Booking cannot be cancelled");
  b.setStatus(BookingStatus.CANCELLED);
  notifications.save(Notification.builder()
          .user(b.getUser())
          .booking(b)
          .type(NotificationType.BOOKING_CANCELLED)
          .message("Booking cancelled: " + r.reason())
          .sent(false)
          .build());
  events.publishEvent(new BookingCancelledEvent(b.getId(), b.getUser().getId()));
  return dto(b);
 }

 @Transactional
 public BookingDto rescheduleBooking(Long id, RescheduleBookingRequest r) {
  validTime(r.startTime(), r.endTime());
  Booking b = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found"));
  if (b.getStatus() == BookingStatus.CANCELLED || b.getStatus() == BookingStatus.COMPLETED)
   throw new ConflictException("Booking cannot be rescheduled");
  rooms.lockById(b.getRoom().getId()).orElseThrow();
  if (bookings.existsOverlappingExcept(b.getRoom().getId(), b.getId(), r.startTime(), r.endTime(), ACTIVE))
   throw new ConflictException("Room already has active booking for this time");
  if (blocks.existsOverlapping(b.getRoom().getId(), r.startTime(), r.endTime()))
   throw new ConflictException("Room is blocked for this time");
  b.setStartTime(r.startTime());
  b.setEndTime(r.endTime());
  notifications.save(Notification.builder()
          .user(b.getUser())
          .booking(b)
          .type(NotificationType.BOOKING_RESCHEDULED)
          .message("Booking rescheduled")
          .sent(false)
          .build());
  return dto(b);
 }

 @Transactional
 public BookingDto confirmBooking(Long id) {
  Booking b = bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking not found"));
  if (b.getStatus() != BookingStatus.PENDING)
   throw new ConflictException("Only pending booking can be confirmed");
  b.setStatus(BookingStatus.CONFIRMED);
  notifications.save(Notification.builder()
          .user(b.getUser())
          .booking(b)
          .type(NotificationType.BOOKING_CONFIRMED)
          .message("Booking confirmed")
          .sent(false)
          .build());
  return dto(b);
 }

 @Transactional
 public void assignEquipment(AssignEquipmentRequest r) {
  Room room = rooms.findById(r.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
  Equipment eq = equipment.findById(r.equipmentId()).orElseThrow(() -> new NotFoundException("Equipment not found"));
  if (roomEquipment.existsByRoomIdAndEquipmentId(r.roomId(), r.equipmentId()))
   throw new ConflictException("Equipment already assigned to room");
  roomEquipment.save(RoomEquipment.builder()
          .room(room)
          .equipment(eq)
          .quantity(r.quantity())
          .build());
 }

 @Transactional
 public void blockRoom(BlockRoomRequest r) {
  validTime(r.startTime(), r.endTime());
  Room room = rooms.lockById(r.roomId()).orElseThrow(() -> new NotFoundException("Room not found"));
  if (bookings.existsOverlapping(room.getId(), r.startTime(), r.endTime(), List.of(BookingStatus.CONFIRMED)))
   throw new ConflictException("Cannot block room with confirmed booking");
  if (blocks.existsOverlapping(room.getId(), r.startTime(), r.endTime()))
   throw new ConflictException("Room already blocked");
  blocks.save(RoomBlock.builder()
          .room(room)
          .startTime(r.startTime())
          .endTime(r.endTime())
          .reason(r.reason())
          .build());
 }

 public Page<BookingDto> search(BookingStatus status, Long roomId, LocalDateTime from, LocalDateTime to, Pageable p) {
  return bookings.search(status, roomId, from, to, p).map(this::dto);
 }
}