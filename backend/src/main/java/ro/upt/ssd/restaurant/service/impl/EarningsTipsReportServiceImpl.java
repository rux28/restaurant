package ro.upt.ssd.restaurant.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.config.ReservationSettings;
import ro.upt.ssd.restaurant.dto.EarningsTipsReportDto;
import ro.upt.ssd.restaurant.entity.OrderSettlement;
import ro.upt.ssd.restaurant.entity.SettlementPayment;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;
import ro.upt.ssd.restaurant.exceptions.InvalidOperationException;
import ro.upt.ssd.restaurant.repository.OrderSettlementRepository;
import ro.upt.ssd.restaurant.service.EarningsTipsReportService;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EarningsTipsReportServiceImpl implements EarningsTipsReportService {
    @Autowired
    private OrderSettlementRepository settlementRepository;

    @Autowired
    private ReservationSettings settings;

    @Override
    public EarningsTipsReportDto getReport(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new InvalidOperationException("Start date and end date are required");
        }
        if (startDate.isAfter(endDate)) {
            throw new InvalidOperationException("Start date must be on or before end date");
        }

        Instant start;
        Instant end;
        try {
            start = startDate.atStartOfDay(settings.getZone()).toInstant();
            end = endDate.plusDays(1).atStartOfDay(settings.getZone()).toInstant();
        } catch (DateTimeException | ArithmeticException exception) {
            throw new InvalidOperationException("Date range cannot be represented");
        }

        List<OrderSettlement> settlements = settlementRepository
                .findBySettledAtGreaterThanEqualAndSettledAtLessThanOrderBySettledAtAscIdAsc(start, end);
        Map<Long, StaffAccumulator> totalsByStaff = new HashMap<>();
        Map<SettlementPaymentMethod, Long> totalsByPaymentMethod = new EnumMap<>(SettlementPaymentMethod.class);
        long totalSalesCents = 0;
        long totalTipsCents = 0;
        long settlementCount = 0;
        long tippedSettlementCount = 0;

        for (OrderSettlement settlement : settlements) {
            User staff = settlement.getSettledBy();
            long staffId = staff.getId();
            long tipsCents = Math.addExact(settlement.getAutomaticTipCents(), settlement.getManualTipCents());
            settlementCount = Math.addExact(settlementCount, 1);
            if (settlement.getAutomaticTipCents() > 0 || settlement.getManualTipCents() > 0) {
                tippedSettlementCount = Math.addExact(tippedSettlementCount, 1);
            }
            totalsByStaff.computeIfAbsent(staffId, ignored -> new StaffAccumulator(staff)).add(
                    settlement.getBillCents(), tipsCents);
            totalSalesCents = Math.addExact(totalSalesCents, settlement.getBillCents());
            totalTipsCents = Math.addExact(totalTipsCents, tipsCents);
            for (SettlementPayment payment : settlement.getPayments()) {
                totalsByPaymentMethod.merge(payment.getMethod(), payment.getAmountCents(), Math::addExact);
            }
        }

        List<EarningsTipsReportDto.StaffTotals> staffTotals = new ArrayList<>();
        totalsByStaff.forEach((staffId, accumulator) -> staffTotals.add(accumulator.toDto(staffId)));
        staffTotals.sort(Comparator.comparing(EarningsTipsReportDto.StaffTotals::staffName,
                        String.CASE_INSENSITIVE_ORDER)
                .thenComparing(EarningsTipsReportDto.StaffTotals::staffId));

        List<EarningsTipsReportDto.PaymentMethodTotals> paymentMethodTotals = new ArrayList<>();
        for (SettlementPaymentMethod method : SettlementPaymentMethod.values()) {
            Long amountCents = totalsByPaymentMethod.get(method);
            if (amountCents != null) {
                paymentMethodTotals.add(new EarningsTipsReportDto.PaymentMethodTotals(method, amountCents));
            }
        }

        return new EarningsTipsReportDto(startDate, endDate, totalSalesCents, totalTipsCents,
                Math.addExact(totalSalesCents, totalTipsCents), settlementCount, tippedSettlementCount,
                staffTotals, paymentMethodTotals);
    }

    private static class StaffAccumulator {
        private final String name;
        private long salesCents;
        private long tipsCents;

        private StaffAccumulator(User staff) {
            this.name = staff.getName() == null || staff.getName().isBlank()
                    ? (staff.getEmail() == null || staff.getEmail().isBlank()
                    ? String.valueOf(staff.getId()) : staff.getEmail())
                    : staff.getName();
        }

        private void add(long salesCents, long tipsCents) {
            this.salesCents = Math.addExact(this.salesCents, salesCents);
            this.tipsCents = Math.addExact(this.tipsCents, tipsCents);
        }

        private EarningsTipsReportDto.StaffTotals toDto(Long staffId) {
            return new EarningsTipsReportDto.StaffTotals(staffId, name, salesCents, tipsCents);
        }
    }
}