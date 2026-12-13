package ro.upt.ssd.restaurant.dto;

import lombok.*;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;
import ro.upt.ssd.restaurant.enums.OrderItemStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// A table's open order. When the table has no order yet: id is null and items is empty.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class OrderDto {
    private Long id;

    private Long tableId;

    private Integer tableNumber;

    private DineInOrderStatus status;

    private String waiterName;

    private Instant openedAt;

    private List<Item> items;

    private BigDecimal total;

    // Items not sent to the kitchen yet
    private Integer pendingCount;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @ToString
    @Builder
    public static class Item {
        private Long id;

        private Long menuItemId;

        private String name;

        private BigDecimal unitPrice;

        private Integer quantity;

        private BigDecimal lineTotal;

        private String notes;

        private OrderItemStatus status;

        private Instant sentAt;

        // False if the dish was taken off the menu or marked unavailable after it was added
        private Boolean available;
    }
}
