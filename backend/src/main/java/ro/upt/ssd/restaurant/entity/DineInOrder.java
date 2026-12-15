package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// A table's order while guests are seated (UC-5). A table has at most one OPEN order.
// ("order" is a reserved word in SQL, hence dine_in_orders)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "dine_in_orders")
@Table(name = "dine_in_orders", schema = "public")
public class DineInOrder {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "TABLE_ID", nullable = false)
    private RestaurantTable table;

    // Waiter who opened the order
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "WAITER_ID", nullable = false)
    private User waiter;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false)
    private DineInOrderStatus status;

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "OPENED_AT", nullable = false, updatable = false)
    private Instant openedAt;

    @Column(name = "CLOSED_AT")
    private Instant closedAt;
}
