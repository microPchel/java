package com.example.roombooking.repository;
import com.example.roombooking.entity.RoomBlock;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;import java.time.LocalDateTime;
public interface RoomBlockRepository extends JpaRepository<RoomBlock, Long> {
 @Query("select count(rb)>0 from RoomBlock rb where rb.room.id=:roomId and rb.startTime < :end and rb.endTime > :start")
 boolean existsOverlapping(@Param("roomId") Long roomId,@Param("start") LocalDateTime start,@Param("end") LocalDateTime end);
}
