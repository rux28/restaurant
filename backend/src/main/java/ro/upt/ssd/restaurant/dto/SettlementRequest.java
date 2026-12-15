package ro.upt.ssd.restaurant.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class SettlementRequest {
    public static final long MAX_AMOUNT_CENTS = 9_007_199_254_740_991L;
    public static final int MAX_PAYMENT_ROWS = 50;

    @NotNull(message = "Order is required")
    @Min(value = 1, message = "Order id must be positive")
    private Long orderId;

    @NotNull(message = "Expected bill is required")
    @Min(value = 1, message = "Expected bill must be positive")
    @Max(value = MAX_AMOUNT_CENTS, message = "Expected bill exceeds the supported amount")
    @Digits(integer = 16, fraction = 0, message = "Expected bill must be whole cents")
    private BigDecimal expectedBillCents;

    @NotEmpty(message = "At least one payment is required")
    @Size(max = MAX_PAYMENT_ROWS, message = "At most 50 payment rows are allowed")
    private List<@Valid SettlementPaymentRequest> payments;

    @NotNull(message = "Manual tip is required")
    @Min(value = 0, message = "Manual tip cannot be negative")
    @Max(value = MAX_AMOUNT_CENTS, message = "Manual tip exceeds the supported amount")
    @Digits(integer = 16, fraction = 0, message = "Manual tip must be whole cents")
    private BigDecimal manualTipCents;
}