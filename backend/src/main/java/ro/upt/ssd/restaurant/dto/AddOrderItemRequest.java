package ro.upt.ssd.restaurant.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class AddOrderItemRequest {
    @NotNull(message = "Menu item is required")
    private Long menuItemId;

    // Defaults to 1
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 50, message = "Quantity must be at most 50")
    private Integer quantity;

    @Size(max = 200, message = "Notes must be at most 200 characters")
    private String notes;
}
