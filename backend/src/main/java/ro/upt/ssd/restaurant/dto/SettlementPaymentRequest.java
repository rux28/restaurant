package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class SettlementPaymentRequest {
    @NotNull(message = "Payment method is required")
    private SettlementPaymentMethod method;

    @NotNull(message = "Payment amount is required")
    @Min(value = 1, message = "Payment amount must be positive")
    @Max(value = SettlementRequest.MAX_AMOUNT_CENTS, message = "Payment amount exceeds the supported amount")
    @Digits(integer = 16, fraction = 0, message = "Payment amount must be whole cents")
    private BigDecimal amountCents;
}