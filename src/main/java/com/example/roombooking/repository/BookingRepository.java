package com.example.roombooking.repository;

import com.example.roombooking.entity.Booking;
import com.example.roombooking.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {
    @Query("""
            select count(b) > 0
            from Booking b
            where b.room.id = :roomId
              and b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            """)
    boolean existsOverlapping(@Param("roomId") Long roomId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("statuses") List<BookingStatus> statuses);

    @Query("""
            select count(b) > 0
            from Booking b
            where b.room.id = :roomId
              and b.id <> :bookingId
              and b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            """)
    boolean existsOverlappingExcept(@Param("roomId") Long roomId,
                                    @Param("bookingId") Long bookingId,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end,
                                    @Param("statuses") List<BookingStatus> statuses);

    default Page<Booking> search(BookingStatus status,
                                 Long roomId,
                                 LocalDateTime from,
                                 LocalDateTime to,
                                 Pageable pageable) {
        Specification<Booking> spec = Specification.where(null);

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (roomId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("room").get("id"), roomId));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startTime"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("endTime"), to));
        }

        return findAll(spec, pageable);
    }

    @Query("""
            select count(b)
            from Booking b
            where b.room.id = :roomId
              and b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            """)
    long countActiveOverlapping(@Param("roomId") Long roomId,
                                @Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end,
                                @Param("statuses") List<BookingStatus> statuses);

    List<Booking> findByEndTimeBeforeAndStatus(LocalDateTime now, BookingStatus status);
}
