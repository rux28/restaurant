package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.ReservationDto;
import ro.upt.ssd.restaurant.dto.ReservationRequest;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.mapper.ReservationMapper;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.ReservationService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// UC-2 Reserve a table. Any signed-in user (SecurityConfig: anyRequest().authenticated())
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    @Autowired
    private ReservationService reservationService;

    @Autowired
    private Clock clock;

    // GET /api/reservations/availability?date=2026-12-20&partySize=4
    @GetMapping("/availability")
    public ResponseEntity<?> getAvailability(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                             @RequestParam int partySize) {
        return ResponseEntity.ok(reservationService.getAvailability(date, partySize));
    }

    @PostMapping
    public ResponseEntity<?> createReservation(@AuthenticationPrincipal AuthUser user,
                                               @Validated @RequestBody ReservationRequest request) {
        Reservation created = reservationService.createReservation(user.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(created));
    }

    @GetMapping("/mine")
    public ResponseEntity<?> getMyReservations(@AuthenticationPrincipal AuthUser user) {
        List<ReservationDto> reservations = reservationService.getMyReservations(user.id()).stream()
                .map(this::toDto)
                .toList();
        return ResponseEntity.ok(reservations);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancelReservation(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return ResponseEntity.ok(toDto(reservationService.cancelReservation(user.id(), id)));
    }

    private ReservationDto toDto(Reservation reservation) {
        return ReservationMapper.mapReservationToDto(reservation, LocalDateTime.now(clock));
    }
}
