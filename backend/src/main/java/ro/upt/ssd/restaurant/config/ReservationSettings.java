package ro.upt.ssd.restaurant.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;

// Reservation rules, set in application.properties (app.reservations.*). Defaults are used when a property is missing.
@Getter
@Component
public class ReservationSettings {
    // First time a table can be booked
    private final LocalTime openingTime;

    // Last time a booking can start (closing time minus the booking duration)
    private final LocalTime lastStartTime;

    // Bookable times are every slotMinutes from openingTime: 12:00, 12:30, ...
    private final int slotMinutes;

    // How long a booking holds its table
    private final Duration duration;

    private final int maxDaysAhead;

    private final int maxPartySize;

    // The restaurant's time zone; reservation times are stored as local times in this zone
    private final ZoneId zone;

    public ReservationSettings(
            @Value("${app.reservations.opening-time:12:00}") LocalTime openingTime,
            @Value("${app.reservations.last-start-time:21:00}") LocalTime lastStartTime,
            @Value("${app.reservations.slot-minutes:30}") int slotMinutes,
            @Value("${app.reservations.duration-minutes:120}") int durationMinutes,
            @Value("${app.reservations.max-days-ahead:60}") int maxDaysAhead,
            @Value("${app.reservations.max-party-size:20}") int maxPartySize,
            @Value("${app.reservations.zone:Europe/Bucharest}") String zone) {
        this.openingTime = openingTime;
        this.lastStartTime = lastStartTime;
        this.slotMinutes = slotMinutes;
        this.duration = Duration.ofMinutes(durationMinutes);
        this.maxDaysAhead = maxDaysAhead;
        this.maxPartySize = maxPartySize;
        this.zone = ZoneId.of(zone);
    }
}
