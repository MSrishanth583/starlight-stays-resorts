
package com.starlight.room.repository;

import com.starlight.room.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByRoomTypeIgnoreCase(String roomType);

    List<Room> findByPropertyId(Long propertyId);

    List<Room> findByPropertyIdAndRoomTypeIgnoreCase(
            Long propertyId, String roomType);

    List<Room> findByStatusIgnoreCase(String status);

    List<Room> findByPropertyIdIn(List<Long> propertyIds);
}
