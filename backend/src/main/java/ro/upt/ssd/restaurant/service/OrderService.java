package ro.upt.ssd.restaurant.service;

import ro.upt.ssd.restaurant.dto.SettlementRequest;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.entity.OrderSettlement;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.security.AuthUser;

import java.util.Optional;

// UC-5 Enter a dine-in order. Only the waiter who claimed the table may change its order.
public interface OrderService {
    RestaurantTable getTable(Long tableId);

    // The table's open order, if any. Its waiter and managers may look at it.
    Optional<DineInOrder> getOpenOrder(AuthUser user, Long tableId);

    DineInOrder addItem(Long waiterId, Long tableId, Long menuItemId, int quantity, String notes);

    DineInOrder updateItem(Long waiterId, Long tableId, Long itemId, int quantity, String notes);

    // Empty when that was the last item and nothing had been sent: the order is dropped
    Optional<DineInOrder> removeItem(Long waiterId, Long tableId, Long itemId);

    DineInOrder sendToKitchen(Long waiterId, Long tableId);

    OrderSettlement settle(Long waiterId, Long tableId, SettlementRequest request);
}
