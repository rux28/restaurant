package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.dto.SettlementPaymentRequest;
import ro.upt.ssd.restaurant.dto.SettlementRequest;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.entity.OrderItem;
import ro.upt.ssd.restaurant.entity.OrderSettlement;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.SettlementPayment;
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
import ro.upt.ssd.restaurant.repository.OrderSettlementRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.OrderService;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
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
    private static final BigInteger MAX_SETTLEMENT_CENTS = BigInteger.valueOf(SettlementRequest.MAX_AMOUNT_CENTS);

    @Autowired
    private DineInOrderRepository orderRepository;

    @Autowired
    private OrderSettlementRepository settlementRepository;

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
        RestaurantTable table = lockTable(tableId);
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

    @Override
    @Transactional
    public OrderSettlement settle(Long waiterId, Long tableId, SettlementRequest request) {
        validateSettlementRequest(request);
        RestaurantTable table = lockTable(tableId);

        Optional<OrderSettlement> existingSettlement = settlementRepository.findByOrderId(request.getOrderId());
        if (existingSettlement.isPresent()) {
            OrderSettlement existing = existingSettlement.get();
            if (!existing.getOrder().getTable().getId().equals(tableId)) {
                throw new ConflictException("The requested order does not belong to this table");
            }
            if (isIdenticalRetry(existing, waiterId, request)) {
                return existing;
            }
            throw new ConflictException("This order has already been settled with a different request");
        }

        requireClaimer(table, waiterId);
        DineInOrder order = orderRepository.findByTableIdAndStatus(tableId, DineInOrderStatus.OPEN)
                .filter(openOrder -> openOrder.getId().equals(request.getOrderId()))
                .orElseThrow(() -> new ConflictException("The requested order is no longer open for this table"));
        if (order.getItems().isEmpty()) {
            throw new InvalidOperationException("An empty order cannot be settled");
        }
        if (order.getItems().stream().anyMatch(item -> item.getStatus() != OrderItemStatus.SENT)) {
            throw new InvalidOperationException("Send all order items to the kitchen before settling the bill");
        }

        long billCents = calculateBillCents(order);
        if (billCents != request.getExpectedBillCents().longValueExact()) {
            throw new ConflictException("The order total has changed. Refresh the order and try again");
        }

        BigInteger totalPaidCents = request.getPayments().stream()
                .map(payment -> BigInteger.valueOf(payment.getAmountCents().longValueExact()))
                .reduce(BigInteger.ZERO, BigInteger::add);
        if (totalPaidCents.compareTo(BigInteger.valueOf(billCents)) < 0) {
            throw new InvalidOperationException("Payments must cover the bill total");
        }
        if (totalPaidCents.compareTo(MAX_SETTLEMENT_CENTS) > 0) {
            throw new InvalidOperationException("The total payment exceeds the supported amount");
        }
        long automaticTipCents = totalPaidCents.subtract(BigInteger.valueOf(billCents)).longValueExact();
        BigInteger totalTipCents = BigInteger.valueOf(automaticTipCents)
                .add(BigInteger.valueOf(request.getManualTipCents().longValueExact()));
        if (totalTipCents.compareTo(MAX_SETTLEMENT_CENTS) > 0) {
            throw new InvalidOperationException("The total tip exceeds the supported amount");
        }

        Instant settledAt = Instant.now(clock);
        OrderSettlement settlement = OrderSettlement.builder()
                .order(order)
                .settledBy(userRepository.getReferenceById(waiterId))
                .settledAt(settledAt)
                .billCents(billCents)
                .automaticTipCents(automaticTipCents)
                .manualTipCents(request.getManualTipCents().longValueExact())
                .payments(new ArrayList<>())
                .build();
        request.getPayments().forEach(payment -> settlement.getPayments().add(SettlementPayment.builder()
                .settlement(settlement)
                .method(payment.getMethod())
                .amountCents(payment.getAmountCents().longValueExact())
                .build()));

        settlementRepository.saveAndFlush(settlement);
        order.setStatus(DineInOrderStatus.CLOSED);
        order.setClosedAt(settledAt);
        orderRepository.save(order);
        table.setClaimedBy(null);
        table.setClaimedAt(null);
        tableRepository.saveAndFlush(table);
        return settlement;
    }

    // --- Rules ---

    private void validateSettlementRequest(SettlementRequest request) {
        if (request == null
                || request.getOrderId() == null || request.getOrderId() <= 0
                || !isSupportedAmount(request.getExpectedBillCents(), false)
                || !isSupportedAmount(request.getManualTipCents(), true)
                || request.getPayments() == null || request.getPayments().isEmpty()
                || request.getPayments().size() > SettlementRequest.MAX_PAYMENT_ROWS) {
            throw new InvalidOperationException("Settlement details are invalid");
        }
        if (request.getPayments().stream().anyMatch(payment -> payment == null
                || payment.getMethod() == null || !isSupportedAmount(payment.getAmountCents(), false))) {
            throw new InvalidOperationException("Each payment needs a supported method and positive amount");
        }
    }

    private boolean isSupportedAmount(BigDecimal amount, boolean allowZero) {
        if (amount == null) {
            return false;
        }
        try {
            long cents = amount.longValueExact();
            return (allowZero ? cents >= 0 : cents > 0)
                    && cents <= SettlementRequest.MAX_AMOUNT_CENTS;
        } catch (ArithmeticException exception) {
            return false;
        }
    }

    private boolean isIdenticalRetry(OrderSettlement existing, Long waiterId, SettlementRequest request) {
        if (!existing.getSettledBy().getId().equals(waiterId)
                || existing.getBillCents() != request.getExpectedBillCents().longValueExact()
                || existing.getManualTipCents() != request.getManualTipCents().longValueExact()
                || existing.getPayments().size() != request.getPayments().size()) {
            return false;
        }
        for (int i = 0; i < request.getPayments().size(); i++) {
            SettlementPayment stored = existing.getPayments().get(i);
            SettlementPaymentRequest submitted = request.getPayments().get(i);
            if (stored.getMethod() != submitted.getMethod()
                    || stored.getAmountCents() != submitted.getAmountCents().longValueExact()) {
                return false;
            }
        }
        return true;
    }

    private long calculateBillCents(DineInOrder order) {
        BigDecimal total = order.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        try {
            BigInteger totalCents = total.setScale(2, RoundingMode.UNNECESSARY)
                    .movePointRight(2)
                    .toBigIntegerExact();
            if (totalCents.signum() <= 0 || totalCents.compareTo(MAX_SETTLEMENT_CENTS) > 0) {
                throw new InvalidOperationException("The order total is outside the supported amount range");
            }
            return totalCents.longValueExact();
        } catch (ArithmeticException exception) {
            throw new InvalidOperationException("The order total is outside the supported amount range");
        }
    }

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
        RestaurantTable table = lockTable(tableId);
        requireClaimer(table, waiterId);
        return orderRepository.findByTableIdAndStatus(tableId, DineInOrderStatus.OPEN)
                .orElseThrow(() -> new EntityNotFoundException("Table " + table.getNumber() + " has no open order"));
    }

    private RestaurantTable lockTable(Long tableId) {
        return tableRepository.findByIdForUpdate(tableId)
                .filter(table -> !table.getArchived())
                .orElseThrow(() -> new EntityNotFoundException("Table not found"));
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
