package ro.upt.ssd.restaurant.dto;

import lombok.*;
import ro.upt.ssd.restaurant.enums.TableArea;
import ro.upt.ssd.restaurant.enums.TableStatus;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
public class TableDto {
    private Long id;

    private Integer number;

    private Integer seats;

    private TableArea area;

    private TableStatus status;

    // Set when status is CLAIMED
    private Long claimedById;

    private String claimedByName;

    private Instant claimedAt;

    // Set when a confirmed reservation holds the table now or within the next 30 minutes
    private String reservationTime;

    private Integer reservationPartySize;

    private String reservationGuestName;
}
