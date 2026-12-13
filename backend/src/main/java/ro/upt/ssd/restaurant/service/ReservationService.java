package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.dto.AvailabilityDto;
import ro.upt.ssd.restaurant.dto.ReservationRequest;
import ro.upt.ssd.restaurant.entity.Reservation;

import java.time.LocalDate;
import java.util.List;

public interface ReservationService {
    AvailabilityDto getAvailability(LocalDate date, int partySize);

    Reservation createReservation(Long userId, ReservationRequest request);

    List<Reservation> getMyReservations(Long userId);

    Reservation cancelReservation(Long userId, Long reservationId);

    // Every reservation (confirmed and cancelled) starting on that date, for staff
    List<Reservation> getReservationsForDate(LocalDate date);
}
