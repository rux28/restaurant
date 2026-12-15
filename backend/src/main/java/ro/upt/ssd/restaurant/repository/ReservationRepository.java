package ro.upt.ssd.restaurant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    // Bookings that overlap [from, to): they start before `to` and end after `from`
    List<Reservation> findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            ReservationStatus status, LocalDateTime to, LocalDateTime from);

    boolean existsByTableIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            Long tableId, ReservationStatus status, LocalDateTime to, LocalDateTime from);

    boolean existsByUserIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            Long userId, ReservationStatus status, LocalDateTime to, LocalDateTime from);

    boolean existsByTableIdAndStatusAndEndTimeGreaterThan(Long tableId, ReservationStatus status, LocalDateTime time);

    List<Reservation> findByUserIdOrderByStartTimeDesc(Long userId);

    List<Reservation> findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
            LocalDateTime from, LocalDateTime to);

    Optional<Reservation> findByIdAndUserId(Long id, Long userId);
}
