package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "settlement_payments")
@Table(name = "settlement_payments", schema = "public")
public class SettlementPayment {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SETTLEMENT_ID", nullable = false)
    private OrderSettlement settlement;

    @Enumerated(EnumType.STRING)
    @Column(name = "METHOD", nullable = false, length = 16)
    private SettlementPaymentMethod method;

    @Column(name = "AMOUNT_CENTS", nullable = false)
    private Long amountCents;
}