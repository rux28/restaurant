package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.ReservationStatus;

import java.time.Instant;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "reservations")
@Table(name = "reservations", schema = "public")
public class Reservation {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "USER_ID", nullable = false)
    private User user;

    // Assigned automatically: the smallest free table with enough seats
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "TABLE_ID", nullable = false)
    private RestaurantTable table;

    // Local time in the restaurant's zone (see ReservationSettings)
    @Column(name = "START_TIME", nullable = false)
    private LocalDateTime startTime;

    // startTime + booking duration; two bookings on one table may not overlap
    @Column(name = "END_TIME", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "PARTY_SIZE", nullable = false)
    private Integer partySize;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false)
    private ReservationStatus status;

    @Column(name = "NOTES", length = 300)
    private String notes;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "CANCELLED_AT")
    private Instant cancelledAt;
}
