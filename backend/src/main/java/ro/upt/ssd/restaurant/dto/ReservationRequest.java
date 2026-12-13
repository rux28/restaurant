package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class ReservationRequest {
    @NotNull(message = "Date is required")
    private LocalDate date;

    // One of the times returned by GET /api/reservations/availability, e.g. "19:30"
    @NotNull(message = "Time is required")
    private LocalTime time;

    // Upper limit is app.reservations.max-party-size, checked in ReservationServiceImpl
    @NotNull(message = "Party size is required")
    @Min(value = 1, message = "Party size must be at least 1")
    @Max(value = 100, message = "Party size is too large")
    private Integer partySize;

    @Size(max = 300, message = "Notes must be at most 300 characters")
    private String notes;
}
