package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "order_settlements")
@Table(name = "order_settlements", schema = "public", uniqueConstraints =
        @UniqueConstraint(name = "order_settlements_order_unique", columnNames = "ORDER_ID"))
public class OrderSettlement {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ORDER_ID", nullable = false)
    private DineInOrder order;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "SETTLED_BY_ID", nullable = false)
    private User settledBy;

    @Column(name = "SETTLED_AT", nullable = false, updatable = false)
    private Instant settledAt;

    @Column(name = "BILL_CENTS", nullable = false)
    private Long billCents;

    @Column(name = "AUTOMATIC_TIP_CENTS", nullable = false)
    private Long automaticTipCents;

    @Column(name = "MANUAL_TIP_CENTS", nullable = false)
    private Long manualTipCents;

    @Builder.Default
    @OneToMany(mappedBy = "settlement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<SettlementPayment> payments = new ArrayList<>();
}