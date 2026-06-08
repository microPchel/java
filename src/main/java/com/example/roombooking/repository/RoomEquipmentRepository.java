package com.example.roombooking.repository;

import com.example.roombooking.entity.RoomEquipment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomEquipmentRepository extends JpaRepository<RoomEquipment, Long> {
    boolean existsByRoomIdAndEquipmentId(Long roomId, Long equipmentId);
}