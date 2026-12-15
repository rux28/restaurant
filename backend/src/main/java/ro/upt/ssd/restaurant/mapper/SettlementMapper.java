package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.SettlementResponse;
import ro.upt.ssd.restaurant.entity.OrderSettlement;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class SettlementMapper {
    private SettlementMapper() {
    }

    public static SettlementResponse map(OrderSettlement settlement) {
        long totalTipCents = Math.addExact(settlement.getAutomaticTipCents(), settlement.getManualTipCents());
        BigDecimal tipPercentage = BigDecimal.valueOf(totalTipCents)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(settlement.getBillCents()), 2, RoundingMode.HALF_UP);
        return new SettlementResponse(
                settlement.getOrder().getId(),
                settlement.getPayments().stream()
                        .map(payment -> new SettlementResponse.Payment(payment.getMethod(), payment.getAmountCents()))
                        .toList(),
                settlement.getBillCents(),
                settlement.getAutomaticTipCents(),
                settlement.getManualTipCents(),
                totalTipCents,
                tipPercentage,
                settlement.getSettledAt());
    }
}