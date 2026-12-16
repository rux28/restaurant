package ro.upt.ssd.restaurant.dto;

import java.time.LocalDate;
import java.util.List;
import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;

public record EarningsTipsReportDto(
        LocalDate startDate,
        LocalDate endDate,
        long totalSalesCents,
        long totalTipsCents,
        long totalPaymentsReceivedCents,
        long settlementCount,
        long tippedSettlementCount,
        List<StaffTotals> staff,
        List<PaymentMethodTotals> paymentMethods) {
    public EarningsTipsReportDto {
        staff = List.copyOf(staff);
        paymentMethods = List.copyOf(paymentMethods);
    }

    public record StaffTotals(Long staffId, String staffName, long salesCents, long tipsCents) {
    }

    public record PaymentMethodTotals(SettlementPaymentMethod method, long amountCents) {
    }
}