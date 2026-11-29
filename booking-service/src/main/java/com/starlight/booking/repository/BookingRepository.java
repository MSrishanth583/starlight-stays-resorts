
package com.starlight.booking.repository;

import com.starlight.booking.entity.Booking;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("select count(b) from Booking b " +
           "where b.roomId = :roomId " +
           "and b.status = 'CONFIRMED' " +
           "and b.checkIn < :checkOut " +
           "and b.checkOut > :checkIn")
    long countOverlaps(
        @Param("roomId") Long roomId,
        @Param("checkIn") LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut
    );

    List<Booking> findByUserId(Long userId);

    long countByStatus(String status);

    // Find all confirmed bookings that include the requested date
    @Query("select b from Booking b " +
           "where b.status = 'CONFIRMED' " +
           "and b.checkIn <= :date " +
           "and b.checkOut > :date")
    List<Booking> findConfirmedBookingsOnDate(
        @Param("date") LocalDate date
    );
}
