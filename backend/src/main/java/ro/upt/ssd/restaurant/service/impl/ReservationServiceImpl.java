package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.config.ReservationSettings;
import ro.upt.ssd.restaurant.dto.AvailabilityDto;
import ro.upt.ssd.restaurant.dto.ReservationRequest;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.ReservationStatus;
import ro.upt.ssd.restaurant.exceptions.AccountAccessException;
import ro.upt.ssd.restaurant.exceptions.ConflictException;
import ro.upt.ssd.restaurant.exceptions.InvalidOperationException;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.repository.ReservationRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.service.ReservationService;
import ro.upt.ssd.restaurant.service.impl.ReservationEmailListener.ReservationEmail;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static ro.upt.ssd.restaurant.mapper.ReservationMapper.TIME_FORMAT;

/*
 * UC-2 Reserve a table.
 * A booking holds one table for ReservationSettings.duration. The client picks a date, time and party size;
 * the system gives them the smallest free table with enough seats. Two confirmed bookings on the same table
 * may never overlap.
 */
@Service
public class ReservationServiceImpl implements ReservationService {
    private static final DateTimeFormatter EMAIL_DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    // Smallest table that fits first, so big tables stay free for big groups
    private static final Comparator<RestaurantTable> BEST_FIT = Comparator
            .comparing(RestaurantTable::getSeats)
            .thenComparing(RestaurantTable::getNumber);

    private static final int MAX_SUGGESTIONS = 3;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationSettings settings;

    @Autowired
    private Clock clock;

    @Autowired
    private ApplicationEventPublisher events;

    @Override
    public AvailabilityDto getAvailability(LocalDate date, int partySize) {
        List<RestaurantTable> tables = tablesThatFit(partySize);
        requireBookableDate(date);
        List<Reservation> booked = bookingsOn(date);
        LocalDateTime now = LocalDateTime.now(clock);

        List<AvailabilityDto.Slot> slots = slotsOn(date).stream()
                .filter(start -> start.isAfter(now))
                .map(start -> new AvailabilityDto.Slot(
                        start.format(TIME_FORMAT),
                        tables.stream().anyMatch(table -> isFree(table, start, booked))))
                .toList();
        return AvailabilityDto.builder().date(date).partySize(partySize).slots(slots).build();
    }

    @Override
    @Transactional
    public Reservation createReservation(Long userId, ReservationRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (Boolean.TRUE.equals(user.getBanned())) {
            throw new AccountAccessException("Your account can't make reservations. Please contact the restaurant.");
        }

        int partySize = request.getPartySize();
        List<RestaurantTable> candidates = tablesThatFit(partySize);
        LocalDateTime start = LocalDateTime.of(request.getDate(), request.getTime());
        requireBookableSlot(start);
        LocalDateTime end = start.plus(settings.getDuration());

        if (reservationRepository.existsByUserIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                userId, ReservationStatus.CONFIRMED, end, start)) {
            throw new ConflictException("You already have a reservation at that time");
        }

        for (RestaurantTable candidate : candidates) {
            // Lock the table row, then re-check: another booking may have taken it a moment ago
            RestaurantTable table = tableRepository.findByIdForUpdate(candidate.getId()).orElse(null);
            if (table == null || table.getArchived()) {
                continue;
            }
            boolean taken = reservationRepository.existsByTableIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                    table.getId(), ReservationStatus.CONFIRMED, end, start);
            if (taken) {
                continue;
            }

            Reservation reservation = reservationRepository.save(Reservation.builder()
                    .user(user)
                    .table(table)
                    .startTime(start)
                    .endTime(end)
                    .partySize(partySize)
                    .status(ReservationStatus.CONFIRMED)
                    .notes(request.getNotes() == null || request.getNotes().isBlank() ? null : request.getNotes().trim())
                    .createdAt(Instant.now(clock))
                    .build());
            events.publishEvent(confirmationEmail(reservation));
            return reservation;
        }

        throw new ConflictException(noTableMessage(request.getDate(), start, partySize));
    }

    @Override
    public List<Reservation> getMyReservations(Long userId) {
        return reservationRepository.findByUserIdOrderByStartTimeDesc(userId);
    }

    @Override
    @Transactional
    public Reservation cancelReservation(Long userId, Long reservationId) {
        Reservation reservation = reservationRepository.findByIdAndUserId(reservationId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Reservation not found"));
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new InvalidOperationException("This reservation is already cancelled");
        }
        if (!reservation.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new InvalidOperationException("Past reservations can't be cancelled");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancelledAt(Instant.now(clock));
        Reservation saved = reservationRepository.save(reservation);
        events.publishEvent(cancellationEmail(saved));
        return saved;
    }

    @Override
    public List<Reservation> getReservationsForDate(LocalDate date) {
        return reservationRepository.findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }

    // --- Rules ---

    private List<RestaurantTable> tablesThatFit(int partySize) {
        if (partySize < 1) {
            throw new InvalidOperationException("Party size must be at least 1");
        }
        if (partySize > settings.getMaxPartySize()) {
            throw new InvalidOperationException("For groups larger than " + settings.getMaxPartySize()
                    + " people, please call the restaurant");
        }
        List<RestaurantTable> tables = tableRepository.findByArchivedFalse().stream()
                .filter(table -> table.getSeats() >= partySize)
                .sorted(BEST_FIT)
                .toList();
        if (tables.isEmpty()) {
            throw new InvalidOperationException("We don't have a table for " + partySize
                    + " people. Please call the restaurant.");
        }
        return tables;
    }

    private void requireBookableDate(LocalDate date) {
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new InvalidOperationException("That date is in the past");
        }
        if (date.isAfter(today.plusDays(settings.getMaxDaysAhead()))) {
            throw new InvalidOperationException("Reservations open " + settings.getMaxDaysAhead() + " days ahead");
        }
    }

    private void requireBookableSlot(LocalDateTime start) {
        requireBookableDate(start.toLocalDate());
        if (!slotsOn(start.toLocalDate()).contains(start)) {
            throw new InvalidOperationException("Please pick one of the offered times");
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidOperationException("That time has already passed");
        }
    }

    // Every bookable start time on a date: openingTime, +slotMinutes, ... up to lastStartTime
    private List<LocalDateTime> slotsOn(LocalDate date) {
        List<LocalDateTime> slots = new ArrayList<>();
        LocalDateTime last = LocalDateTime.of(date, settings.getLastStartTime());
        for (LocalDateTime t = LocalDateTime.of(date, settings.getOpeningTime());
             !t.isAfter(last);
             t = t.plusMinutes(settings.getSlotMinutes())) {
            slots.add(t);
        }
        return slots;
    }

    // Confirmed bookings that touch this date's bookable hours
    private List<Reservation> bookingsOn(LocalDate date) {
        LocalDateTime from = LocalDateTime.of(date, settings.getOpeningTime());
        LocalDateTime to = LocalDateTime.of(date, settings.getLastStartTime()).plus(settings.getDuration());
        return reservationRepository.findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                ReservationStatus.CONFIRMED, to, from);
    }

    private boolean isFree(RestaurantTable table, LocalDateTime start, List<Reservation> booked) {
        LocalDateTime end = start.plus(settings.getDuration());
        return booked.stream().noneMatch(r -> r.getTable().getId().equals(table.getId())
                && r.getStartTime().isBefore(end)
                && r.getEndTime().isAfter(start));
    }

    // "No table for 4 is free at 19:00. Free times that day: 18:30, 20:00."
    private String noTableMessage(LocalDate date, LocalDateTime wanted, int partySize) {
        List<String> suggestions = getAvailability(date, partySize).getSlots().stream()
                .filter(AvailabilityDto.Slot::getAvailable)
                .map(slot -> LocalDateTime.of(date, LocalTime.parse(slot.getTime())))
                .sorted(Comparator.comparing(t -> Math.abs(Duration.between(wanted, t).toMinutes())))
                .limit(MAX_SUGGESTIONS)
                .sorted()
                .map(t -> t.format(TIME_FORMAT))
                .toList();
        String message = "No table for " + partySize + " is free at " + wanted.format(TIME_FORMAT) + ".";
        return suggestions.isEmpty()
                ? message + " There are no free times left that day."
                : message + " Free times that day: " + String.join(", ", suggestions) + ".";
    }

    // --- Emails ---

    private ReservationEmail confirmationEmail(Reservation r) {
        String body = "Hello " + TableMapper.displayName(r.getUser()) + ",\n\n"
                + "Your table at Bega Bistro is booked.\n\n"
                + "Date: " + r.getStartTime().format(EMAIL_DATE) + "\n"
                + "Time: " + r.getStartTime().format(TIME_FORMAT) + "\n"
                + "Guests: " + r.getPartySize() + "\n"
                + "Table: " + r.getTable().getNumber() + "\n"
                + (r.getNotes() == null ? "" : "Notes: " + r.getNotes() + "\n")
                + "\nThe table is held for you until " + r.getEndTime().format(TIME_FORMAT) + ".\n"
                + "You can cancel it from the Reservations page.\n\nSee you soon!\nBega Bistro";
        return new ReservationEmail(r.getUser().getEmail(), "Your reservation is confirmed", body);
    }

    private ReservationEmail cancellationEmail(Reservation r) {
        String body = "Hello " + TableMapper.displayName(r.getUser()) + ",\n\n"
                + "Your reservation for " + r.getPartySize() + " on "
                + r.getStartTime().format(EMAIL_DATE) + " at " + r.getStartTime().format(TIME_FORMAT)
                + " has been cancelled.\n\nBega Bistro";
        return new ReservationEmail(r.getUser().getEmail(), "Your reservation was cancelled", body);
    }
}
