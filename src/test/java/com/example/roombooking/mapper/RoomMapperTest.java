package com.example.roombooking.mapper;

import com.example.roombooking.entity.Room;
import com.example.roombooking.enums.RoomStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RoomMapperTest {
 @Test void mapsRoomToDto(){
  var mapper=new RoomMapper();
  var room=Room.builder().id(1L).name("A").description("d").capacity(10).location("L").status(RoomStatus.AVAILABLE).build();
  var dto=mapper.toDto(room);
  assertEquals("A", dto.name()); assertEquals(10, dto.capacity()); assertEquals(RoomStatus.AVAILABLE, dto.status());
 }
}
