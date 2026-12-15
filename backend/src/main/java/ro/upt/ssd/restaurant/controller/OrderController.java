package ro.upt.ssd.restaurant.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.AddOrderItemRequest;
import ro.upt.ssd.restaurant.dto.OrderDto;
import ro.upt.ssd.restaurant.dto.SettlementRequest;
import ro.upt.ssd.restaurant.dto.SettlementResponse;
import ro.upt.ssd.restaurant.dto.UpdateOrderItemRequest;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.mapper.OrderMapper;
import ro.upt.ssd.restaurant.mapper.SettlementMapper;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.OrderService;

import java.util.Optional;

// UC-5 Enter a dine-in order. Waiters and managers (SecurityConfig: /api/waiter/**)
@RestController
@RequestMapping("/api/waiter/tables/{tableId}/order")
public class OrderController {
    @Autowired
    private OrderService orderService;

    // The table's open order; an empty one (id null) if nothing has been ordered yet
    @GetMapping
    public ResponseEntity<?> getOrder(@AuthenticationPrincipal AuthUser user, @PathVariable Long tableId) {
        return ResponseEntity.ok(toDto(orderService.getOpenOrder(user, tableId), tableId));
    }

    @PostMapping("/items")
    public ResponseEntity<?> addItem(@AuthenticationPrincipal AuthUser waiter,
                                     @PathVariable Long tableId,
                                     @Validated @RequestBody AddOrderItemRequest request) {
        int quantity = request.getQuantity() == null ? 1 : request.getQuantity();
        DineInOrder order = orderService.addItem(waiter.id(), tableId, request.getMenuItemId(), quantity, request.getNotes());
        return ResponseEntity.ok(OrderMapper.mapOrderToDto(order));
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<?> updateItem(@AuthenticationPrincipal AuthUser waiter,
                                        @PathVariable Long tableId,
                                        @PathVariable Long itemId,
                                        @Validated @RequestBody UpdateOrderItemRequest request) {
        DineInOrder order = orderService.updateItem(waiter.id(), tableId, itemId, request.getQuantity(), request.getNotes());
        return ResponseEntity.ok(OrderMapper.mapOrderToDto(order));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<?> removeItem(@AuthenticationPrincipal AuthUser waiter,
                                        @PathVariable Long tableId,
                                        @PathVariable Long itemId) {
        return ResponseEntity.ok(toDto(orderService.removeItem(waiter.id(), tableId, itemId), tableId));
    }

    @PostMapping("/send")
    public ResponseEntity<?> sendToKitchen(@AuthenticationPrincipal AuthUser waiter, @PathVariable Long tableId) {
        return ResponseEntity.ok(OrderMapper.mapOrderToDto(orderService.sendToKitchen(waiter.id(), tableId)));
    }

    @PostMapping("/settlement")
    public ResponseEntity<SettlementResponse> settle(@AuthenticationPrincipal AuthUser waiter,
                                                      @PathVariable Long tableId,
                                                      @Valid @RequestBody SettlementRequest request) {
        return ResponseEntity.ok(SettlementMapper.map(orderService.settle(waiter.id(), tableId, request)));
    }

    private OrderDto toDto(Optional<DineInOrder> order, Long tableId) {
        return order.map(OrderMapper::mapOrderToDto)
                .orElseGet(() -> OrderMapper.emptyOrder(orderService.getTable(tableId)));
    }
}
