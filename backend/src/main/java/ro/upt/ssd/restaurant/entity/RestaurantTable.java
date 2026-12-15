package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.TableArea;

import java.time.Instant;

// "Table" is a reserved word in SQL, hence RestaurantTable / restaurant_tables
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "restaurant_tables")
@Table(name = "restaurant_tables", schema = "public")
public class RestaurantTable {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The number staff and clients use ("table 5"); unique among non-deleted tables
    @Column(name = "NUMBER", nullable = false)
    private Integer number;

    @Column(name = "SEATS", nullable = false)
    private Integer seats;

    @Enumerated(EnumType.STRING)
    @Column(name = "AREA", nullable = false)
    private TableArea area;

    // Waiter who claimed the table for their shift (UC-4); null = nobody
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "CLAIMED_BY_ID")
    private User claimedBy;

    @Column(name = "CLAIMED_AT")
    private Instant claimedAt;

    // Deleted tables are archived, not removed, so past reservations and orders can still point at them
    @Column(name = "ARCHIVED", nullable = false)
    private Boolean archived;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    // Stops two waiters claiming the same table at the same moment: the second save fails with 409
    @Version
    @Column(name = "VERSION")
    private Long version;
}
