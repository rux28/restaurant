package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.entity.OrderItem;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;
import ro.upt.ssd.restaurant.enums.OrderItemStatus;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.exceptions.AccountAccessException;
import ro.upt.ssd.restaurant.exceptions.ConflictException;
import ro.upt.ssd.restaurant.exceptions.InvalidOperationException;
import ro.upt.ssd.restaurant.mapper.OrderMapper;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.repository.DineInOrderRepository;
import ro.upt.ssd.restaurant.repository.MenuItemRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.OrderService;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/*
 * UC-5 Enter a dine-in order.
 * The waiter who claimed a table adds, changes and removes items, then sends the new ones to the kitchen.
 * Sent items are locked. Items that are no longer available can't be added or sent.
 */
@Service
public class OrderServiceImpl implements OrderService {
    private static final int MAX_QUANTITY = 50;

    @Autowired
    private DineInOrderRepository orderRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private Clock clock;

    @Override
    public RestaurantTable getTable(Long tableId) {
        return tableRepository.findByIdAndArchivedFalse(tableId)
                .orElseThrow(() -> new EntityNotFoundException("Table not found"));
    }

    @Override
    public Optional<DineInOrder> getOpenOrder(AuthUser user, Long tableId) {
        RestaurantTable table = getTable(tableId);
        if (user.role() != Role.MANAGER) {
            requireClaimer(table, user.id());
        }
        return orderRepository.findByTableIdAndStatus(tableId, DineInOrderStatus.OPEN);
    }

    @Override
    @Transactional
    public DineInOrder addItem(Long waiterId, Long tableId, Long menuItemId, int quantity, String notes) {
        // Lock the table so two requests can't both open an order for it
        RestaurantTable table = tableRepository.findByIdForUpdate(tableId)
                .filter(t -> !t.getArchived())
                .orElseThrow(() -> new EntityNotFoundException("Table not found"));
        requireClaimer(table, waiterId);

        MenuItem menuItem = menuItemRepository.findById(menuItemId)
                .orElseThrow(() -> new EntityNotFoundException("Menu item not found"));
        if (menuItem.getArchived() || !menuItem.getAvailable()) {
            throw new ConflictException(menuItem.getName() + " is no longer available");
        }

        DineInOrder order = orderRepository.findByTableIdAndStatus(tableId, DineInOrderStatus.OPEN)
                .orElseGet(() -> DineInOrder.builder()
                        .table(table)
                        .waiter(userRepository.getReferenceById(waiterId))
                        .status(DineInOrderStatus.OPEN)
                        .openedAt(Instant.now(clock))
                        .build());

        String cleanNotes = blankToNull(notes);
        // Same dish with the same notes, not sent yet: just raise the quantity
        Optional<OrderItem> same = order.getItems().stream()
                .filter(i -> i.getStatus() == OrderItemStatus.PENDING
                        && i.getMenuItem().getId().equals(menuItemId)
                        && Objects.equals(i.getNotes(), cleanNotes))
                .findFirst();
        if (same.isPresent()) {
            same.get().setQuantity(checkedQuantity(same.get().getQuantity() + quantity));
        } else {
            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .menuItem(menuItem)
                    .name(menuItem.getName())
                    .unitPrice(menuItem.getPrice())
                    .quantity(checkedQuantity(quantity))
                    .notes(cleanNotes)
                    .status(OrderItemStatus.PENDING)
                    .build());
        }
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    public DineInOrder updateItem(Long waiterId, Long tableId, Long itemId, int quantity, String notes) {
        DineInOrder order = getOrderToEdit(waiterId, tableId);
        OrderItem item = getPendingItem(order, itemId);
        item.setQuantity(checkedQuantity(quantity));
        item.setNotes(blankToNull(notes));
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    public Optional<DineInOrder> removeItem(Long waiterId, Long tableId, Long itemId) {
        DineInOrder order = getOrderToEdit(waiterId, tableId);
        OrderItem item = getPendingItem(order, itemId);
        order.getItems().remove(item);
        if (order.getItems().isEmpty()) {
            // Nothing was ever sent: no order, the table is no longer occupied
            orderRepository.delete(order);
            return Optional.empty();
        }
        return Optional.of(orderRepository.save(order));
    }

    @Override
    @Transactional
    public DineInOrder sendToKitchen(Long waiterId, Long tableId) {
        DineInOrder order = getOrderToEdit(waiterId, tableId);
        List<OrderItem> pending = order.getItems().stream()
                .filter(i -> i.getStatus() == OrderItemStatus.PENDING)
                .toList();
        if (pending.isEmpty()) {
            throw new InvalidOperationException("There are no new items to send");
        }

        List<String> unavailable = pending.stream()
                .filter(i -> !OrderMapper.isOrderable(i))
                .map(OrderItem::getName)
                .toList();
        if (!unavailable.isEmpty()) {
            throw new ConflictException("Nothing was sent. No longer available: " + String.join(", ", unavailable)
                    + ". Remove " + (unavailable.size() == 1 ? "it" : "them") + " and send again.");
        }

        Instant now = Instant.now(clock);
        pending.forEach(item -> {
            item.setStatus(OrderItemStatus.SENT);
            item.setSentAt(now);
        });
        return orderRepository.save(order);
    }

    // --- Rules ---

    private void requireClaimer(RestaurantTable table, Long waiterId) {
        if (table.getClaimedBy() == null) {
            throw new AccountAccessException("Claim table " + table.getNumber() + " before taking its order");
        }
        if (!table.getClaimedBy().getId().equals(waiterId)) {
            throw new AccountAccessException("Table " + table.getNumber() + " is served by "
                    + TableMapper.displayName(table.getClaimedBy()));
        }
    }

    private DineInOrder getOrderToEdit(Long waiterId, Long tableId) {
        RestaurantTable table = getTable(tableId);
        requireClaimer(table, waiterId);
        return orderRepository.findByTableIdAndStatus(tableId, DineInOrderStatus.OPEN)
                .orElseThrow(() -> new EntityNotFoundException("Table " + table.getNumber() + " has no open order"));
    }

    private OrderItem getPendingItem(DineInOrder order, Long itemId) {
        OrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Order item not found"));
        if (item.getStatus() != OrderItemStatus.PENDING) {
            throw new InvalidOperationException(item.getName() + " was already sent to the kitchen and can't be changed");
        }
        return item;
    }

    private int checkedQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new InvalidOperationException("Quantity must be between 1 and " + MAX_QUANTITY);
        }
        return quantity;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
