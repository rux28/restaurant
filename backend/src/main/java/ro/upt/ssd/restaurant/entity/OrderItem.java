package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.OrderItemStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "order_items")
@Table(name = "order_items", schema = "public")
public class OrderItem {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ORDER_ID", nullable = false)
    private DineInOrder order;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "MENU_ITEM_ID", nullable = false)
    private MenuItem menuItem;

    // Name and price copied when ordered, so later menu edits don't change this bill
    @Column(name = "NAME", nullable = false, length = 100)
    private String name;

    @Column(name = "UNIT_PRICE", nullable = false, precision = 8, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "QUANTITY", nullable = false)
    private Integer quantity;

    // For the kitchen, e.g. "no onions"
    @Column(name = "NOTES", length = 200)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false)
    private OrderItemStatus status;

    @Column(name = "SENT_AT")
    private Instant sentAt;
}
