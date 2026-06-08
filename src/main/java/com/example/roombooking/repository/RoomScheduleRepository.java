package com.example.roombooking.repository;

import com.example.roombooking.entity.RoomSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RoomScheduleRepository extends JpaRepository<RoomSchedule, Long> {
    List<RoomSchedule> findByRoomId(Long roomId);
}