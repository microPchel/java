package com.example.roombooking.repository;
import com.example.roombooking.entity.Booking;import com.example.roombooking.enums.BookingStatus;import org.springframework.data.domain.*;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;import java.time.LocalDateTime;import java.util.List;
public interface BookingRepository extends JpaRepository<Booking, Long> {
 @Query("select count(b)>0 from Booking b where b.room.id=:roomId and b.status in :statuses and b.startTime < :end and b.endTime > :start")
 boolean existsOverlapping(@Param("roomId") Long roomId,@Param("start") LocalDateTime start,@Param("end") LocalDateTime end,@Param("statuses") List<BookingStatus> statuses);
 @Query("select count(b)>0 from Booking b where b.room.id=:roomId and b.id<>:bookingId and b.status in :statuses and b.startTime < :end and b.endTime > :start")
 boolean existsOverlappingExcept(@Param("roomId") Long roomId,@Param("bookingId") Long bookingId,@Param("start") LocalDateTime start,@Param("end") LocalDateTime end,@Param("statuses") List<BookingStatus> statuses);
 @Query("select b from Booking b where (:status is null or b.status=:status) and (:roomId is null or b.room.id=:roomId) and (:from is null or b.startTime>=:from) and (:to is null or b.endTime<=:to)")
 Page<Booking> search(@Param("status") BookingStatus status,@Param("roomId") Long roomId,@Param("from") LocalDateTime from,@Param("to") LocalDateTime to, Pageable pageable);
 List<Booking> findByEndTimeBeforeAndStatus(LocalDateTime now, BookingStatus status);
}
