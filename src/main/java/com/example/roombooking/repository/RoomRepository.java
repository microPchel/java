package com.example.roombooking.repository;
import com.example.roombooking.entity.Room;import com.example.roombooking.enums.RoomStatus;import jakarta.persistence.LockModeType;import org.springframework.data.domain.*;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;import java.util.Optional;
public interface RoomRepository extends JpaRepository<Room, Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from Room r where r.id=:id") Optional<Room> lockById(@Param("id") Long id);
 @Query("select r from Room r where (:status is null or r.status=:status) and (:minCapacity is null or r.capacity>=:minCapacity) and (:location is null or lower(r.location) like lower(concat('%',:location,'%'))) ")
 Page<Room> search(@Param("status") RoomStatus status,@Param("minCapacity") Integer minCapacity,@Param("location") String location, Pageable pageable);
}
