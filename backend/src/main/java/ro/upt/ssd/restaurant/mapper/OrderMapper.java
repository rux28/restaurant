package ro.upt.ssd.restaurant.mapper;

import ro.upt.ssd.restaurant.dto.OrderDto;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.entity.OrderItem;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.enums.OrderItemStatus;

import java.math.BigDecimal;
import java.util.List;

public class OrderMapper {
    public static OrderDto mapOrderToDto(DineInOrder order) {
        List<OrderDto.Item> items = order.getItems().stream().map(OrderMapper::mapItem).toList();
        return OrderDto.builder()
                .id(order.getId())
                .tableId(order.getTable().getId())
                .tableNumber(order.getTable().getNumber())
                .status(order.getStatus())
                .waiterName(TableMapper.displayName(order.getWaiter()))
                .openedAt(order.getOpenedAt())
                .items(items)
                .total(items.stream().map(OrderDto.Item::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add))
                .pendingCount((int) items.stream().filter(i -> i.getStatus() == OrderItemStatus.PENDING).count())
                .build();
    }

    // The table has no open order yet
    public static OrderDto emptyOrder(RestaurantTable table) {
        return OrderDto.builder()
                .tableId(table.getId())
                .tableNumber(table.getNumber())
                .items(List.of())
                .total(BigDecimal.ZERO)
                .pendingCount(0)
                .build();
    }

    private static OrderDto.Item mapItem(OrderItem item) {
        return OrderDto.Item.builder()
                .id(item.getId())
                .menuItemId(item.getMenuItem().getId())
                .name(item.getName())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .lineTotal(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .notes(item.getNotes())
                .status(item.getStatus())
                .sentAt(item.getSentAt())
                .available(isOrderable(item))
                .build();
    }

    public static boolean isOrderable(OrderItem item) {
        return Boolean.TRUE.equals(item.getMenuItem().getAvailable())
                && !Boolean.TRUE.equals(item.getMenuItem().getArchived());
    }
}
