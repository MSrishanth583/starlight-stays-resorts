package com.starlight.booking.repository;

import com.starlight.booking.entity.Booking;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BookingRepositoryTest {

    @Autowired
    private BookingRepository repo;

    @Test
    void countOverlapsDetectsConfirmedConflictsAndAllowsAdjacentOrCancelled() {
        Booking confirmed = new Booking();
        confirmed.setUserId(1L);
        confirmed.setRoomId(10L);
        confirmed.setCheckIn(LocalDate.of(2027, 1, 10));
        confirmed.setCheckOut(LocalDate.of(2027, 1, 15));
        confirmed.setStatus("CONFIRMED");
        confirmed.setTotalAmount(10000.0);
        repo.save(confirmed);

        Booking cancelled = new Booking();
        cancelled.setUserId(2L);
        cancelled.setRoomId(20L);
        cancelled.setCheckIn(LocalDate.of(2027, 1, 10));
        cancelled.setCheckOut(LocalDate.of(2027, 1, 15));
        cancelled.setStatus("CANCELLED");
        cancelled.setTotalAmount(10000.0);
        repo.save(cancelled);

        // Overlapping range
        assertThat(repo.countOverlaps(10L, LocalDate.of(2027, 1, 12), LocalDate.of(2027, 1, 18))).isEqualTo(1L);
        // Adjacent check-in on existing check-out date is allowed
        assertThat(repo.countOverlaps(10L, LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 18))).isEqualTo(0L);
        // Cancelled booking does not block dates
        assertThat(repo.countOverlaps(20L, LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 13))).isEqualTo(0L);
    }
}
