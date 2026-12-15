package ro.upt.ssd.restaurant.dto;

import lombok.*;
import ro.upt.ssd.restaurant.enums.ReservationStatus;
import ro.upt.ssd.restaurant.enums.TableArea;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
public class ReservationDto {
    private Long id;

    private LocalDate date;

    // "HH:mm"
    private String time;

    private String endTime;

    private Integer partySize;

    private Integer tableNumber;

    private TableArea tableArea;

    private ReservationStatus status;

    private String notes;

    // Who booked; shown to staff
    private String guestName;

    private String guestEmail;

    private String guestPhone;

    // True while a confirmed booking is still in the future (the client can cancel it)
    private Boolean upcoming;

    private Instant createdAt;
}
