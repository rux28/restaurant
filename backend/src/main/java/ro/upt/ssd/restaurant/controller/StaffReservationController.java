package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ro.upt.ssd.restaurant.dto.ReservationDto;
import ro.upt.ssd.restaurant.mapper.ReservationMapper;
import ro.upt.ssd.restaurant.service.ReservationService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// The day's bookings for waiters and managers (SecurityConfig: /api/waiter/**)
@RestController
@RequestMapping("/api/waiter/reservations")
public class StaffReservationController {
    @Autowired
    private ReservationService reservationService;

    @Autowired
    private Clock clock;

    // GET /api/waiter/reservations?date=2026-12-20 (defaults to today)
    @GetMapping
    public ResponseEntity<?> getReservations(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<ReservationDto> reservations = reservationService
                .getReservationsForDate(date == null ? now.toLocalDate() : date).stream()
                .map(r -> ReservationMapper.mapReservationToDto(r, now))
                .toList();
        return ResponseEntity.ok(reservations);
    }
}
