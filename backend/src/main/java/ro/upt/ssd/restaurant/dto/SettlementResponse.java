package ro.upt.ssd.restaurant.dto;

import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SettlementResponse(
        Long orderId,
        List<Payment> payments,
        Long billCents,
        Long automaticTipCents,
        Long manualTipCents,
        Long totalTipCents,
        BigDecimal tipPercentage,
        Instant settledAt) {
    public SettlementResponse {
        payments = List.copyOf(payments);
    }

    public record Payment(SettlementPaymentMethod method, Long amountCents) {
    }
}