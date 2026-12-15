package ro.upt.ssd.restaurant.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import ro.upt.ssd.restaurant.dto.SettlementPaymentRequest;
import ro.upt.ssd.restaurant.dto.SettlementRequest;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.entity.OrderSettlement;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.SettlementPayment;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;
import ro.upt.ssd.restaurant.enums.MenuCategory;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;
import ro.upt.ssd.restaurant.enums.TableArea;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.repository.DineInOrderRepository;
import ro.upt.ssd.restaurant.repository.MenuItemRepository;
import ro.upt.ssd.restaurant.repository.OrderSettlementRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;
import ro.upt.ssd.restaurant.service.OrderService;
import ro.upt.ssd.restaurant.service.TableService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class OrderControllerTest {
    private static final String ANA = "Bearer token-ana";
    private static final String DAN = "Bearer token-dan";
    private static final String MANAGER = "Bearer token-manager";
    private static final String CLIENT = "Bearer token-client";

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private DineInOrderRepository orderRepository;

    @Autowired
    private OrderSettlementRepository settlementRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private TableService tableService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private MockMvc mvc;

    private RestaurantTable table5;

    private RestaurantTable table6;

    private User ana;

    private User dan;

    private MenuItem soup;

    private MenuItem salmon;

    private MenuItem cake;

    @BeforeEach
    void setUp() {
        cleanUp();
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        userRepository.save(user("boss@test.com", "uid-manager", "Boss", Role.MANAGER));
        ana = userRepository.save(user("ana@test.com", "uid-ana", "Ana", Role.WAITER));
        dan = userRepository.save(user("dan@test.com", "uid-dan", "Dan", Role.WAITER));
        userRepository.save(user("client@test.com", "uid-client", "Cli", Role.CLIENT));
        token("token-manager", "uid-manager", "boss@test.com");
        token("token-ana", "uid-ana", "ana@test.com");
        token("token-dan", "uid-dan", "dan@test.com");
        token("token-client", "uid-client", "client@test.com");

        // Ana has claimed table 5; nobody has table 6
        table5 = tableRepository.save(RestaurantTable.builder().number(5).seats(4).area(TableArea.INDOOR)
                .claimedBy(ana).claimedAt(Instant.now()).archived(false).createdAt(Instant.now()).build());
        table6 = tableRepository.save(RestaurantTable.builder().number(6).seats(4).area(TableArea.INDOOR)
                .archived(false).createdAt(Instant.now()).build());

        soup = menuItemRepository.save(menuItem("Fish soup", "24.50", true));
        salmon = menuItemRepository.save(menuItem("Grilled salmon", "59.90", true));
        cake = menuItemRepository.save(menuItem("Papanasi", "22.00", false));
    }

    // Other test classes delete all users, tables and menu items; orders would block that
    @AfterEach
    void cleanUp() {
        settlementRepository.deleteAll();
        orderRepository.deleteAll();
        tableRepository.deleteAll();
        menuItemRepository.deleteAll();
    }

    private User user(String email, String uid, String name, Role role) {
        return User.builder().email(email).firebaseUid(uid).name(name).role(role)
                .status(UserStatus.ACTIVE).banned(false).createdAt(Instant.now()).build();
    }

    private void token(String token, String uid, String email) {
        when(tokenVerifier.verify(token)).thenReturn(new VerifiedToken(uid, email, true, null));
    }

    private MenuItem menuItem(String name, String price, boolean available) {
        return MenuItem.builder().name(name).price(new BigDecimal(price)).category(MenuCategory.MAIN)
                .available(available).archived(false).createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    private String orderUrl(RestaurantTable table) {
        return "/api/waiter/tables/" + table.getId() + "/order";
    }

    private ResultActions settle(String who, RestaurantTable table, String request) throws Exception {
        return mvc.perform(post(orderUrl(table) + "/settlement").header("Authorization", who)
                .contentType(MediaType.APPLICATION_JSON).content(request));
    }

    private String settlementRequest(Long orderId, long expectedBillCents, String payments, long manualTipCents) {
        return "{\"orderId\":" + orderId
                + ",\"expectedBillCents\":" + expectedBillCents
                + ",\"payments\":" + payments
                + ",\"manualTipCents\":" + manualTipCents + "}";
    }

    private ResultActions add(String who, RestaurantTable table, MenuItem item, int quantity, String notes) throws Exception {
        String notesJson = notes == null ? "null" : "\"" + notes + "\"";
        return mvc.perform(post(orderUrl(table) + "/items").header("Authorization", who)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"menuItemId\":" + item.getId() + ",\"quantity\":" + quantity + ",\"notes\":" + notesJson + "}"));
    }

    private Long itemId(int index) {
        return orderRepository.findAll().get(0).getItems().get(index).getId();
    }

    @Test
    void noOrderYet_returnsEmptyOrder() throws Exception {
        mvc.perform(get(orderUrl(table5)).header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.tableNumber").value(5))
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void onlyTheWaiterWhoClaimedTheTable_canOrder() throws Exception {
        add(DAN, table5, soup, 1, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorMessage").value("Table 5 is served by Ana"));
        add(ANA, table6, soup, 1, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorMessage").value("Claim table 6 before taking its order"));
        add(CLIENT, table5, soup, 1, null).andExpect(status().isForbidden());

        // A manager may look at the order but not change it
        add(ANA, table5, soup, 1, null).andExpect(status().isOk());
        mvc.perform(get(orderUrl(table5)).header("Authorization", MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));
        add(MANAGER, table5, soup, 1, null).andExpect(status().isForbidden());
    }

    @Test
    void addingItems_opensOrder_mergesSameDish_andOccupiesTable() throws Exception {
        add(ANA, table5, soup, 1, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.waiterName").value("Ana"))
                .andExpect(jsonPath("$.items[0].status").value("PENDING"));
        add(ANA, table5, soup, 1, null)
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
        add(ANA, table5, soup, 1, "no croutons")
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[1].notes").value("no croutons"));
        add(ANA, table5, salmon, 2, null)
                .andExpect(jsonPath("$.items.length()").value(3))
                // 3 x 24.50 + 2 x 59.90
                .andExpect(jsonPath("$.total").value(193.3))
                .andExpect(jsonPath("$.pendingCount").value(3));

        mvc.perform(get("/api/waiter/tables").header("Authorization", ANA))
                .andExpect(jsonPath("$[?(@.number == 5)].status").value("OCCUPIED"))
                .andExpect(jsonPath("$[?(@.number == 5)].claimedByName").value("Ana"));

        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/release").header("Authorization", ANA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("Table 5 has an open order. Settle the bill before releasing it."));
    }

    @Test
    void unavailableDish_isBlocked() throws Exception {
        add(ANA, table5, cake, 1, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("Papanasi is no longer available"));
    }

    @Test
    void pendingItems_canBeChangedAndRemoved_andRemovingLastFreesTable() throws Exception {
        add(ANA, table5, soup, 1, null);
        add(ANA, table5, salmon, 1, null);

        mvc.perform(patch(orderUrl(table5) + "/items/" + itemId(0)).header("Authorization", ANA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":3,\"notes\":\"extra bread\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.items[0].notes").value("extra bread"));

        mvc.perform(patch(orderUrl(table5) + "/items/" + itemId(0)).header("Authorization", ANA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());

        Long soupLine = itemId(0);
        Long salmonLine = itemId(1);
        mvc.perform(delete(orderUrl(table5) + "/items/" + soupLine).header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));
        mvc.perform(delete(orderUrl(table5) + "/items/" + salmonLine).header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.items.length()").value(0));

        mvc.perform(get("/api/waiter/tables").header("Authorization", ANA))
                .andExpect(jsonPath("$[?(@.number == 5)].status").value("CLAIMED"));
    }

    @Test
    void send_locksItems_andOnlyNewItemsAreSentNextTime() throws Exception {
        add(ANA, table5, soup, 2, null);
        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].status").value("SENT"))
                .andExpect(jsonPath("$.items[0].sentAt").exists())
                .andExpect(jsonPath("$.pendingCount").value(0));

        mvc.perform(patch(orderUrl(table5) + "/items/" + itemId(0)).header("Authorization", ANA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value("Fish soup was already sent to the kitchen and can't be changed"));
        mvc.perform(delete(orderUrl(table5) + "/items/" + itemId(0)).header("Authorization", ANA))
                .andExpect(status().isBadRequest());

        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value("There are no new items to send"));

        // More of the same dish is a new line, not merged into the sent one
        add(ANA, table5, soup, 1, null)
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[1].status").value("PENDING"))
                .andExpect(jsonPath("$.pendingCount").value(1));
    }

    @Test
    void send_isRefused_whenADishWentUnavailable() throws Exception {
        add(ANA, table5, soup, 1, null);
        add(ANA, table5, salmon, 1, null);
        salmon.setAvailable(false);
        menuItemRepository.save(salmon);

        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value(
                        "Nothing was sent. No longer available: Grilled salmon. Remove it and send again."));

        mvc.perform(get(orderUrl(table5)).header("Authorization", ANA))
                .andExpect(jsonPath("$.items[0].status").value("PENDING"))
                .andExpect(jsonPath("$.items[1].available").value(false));
    }

    @Test
    void settlementPersistsSplitPaymentsAndAllowsOnlyOnePerOrder() throws Exception {
        add(ANA, table5, soup, 1, null);
        var order = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN).orElseThrow();
        OrderSettlement settlement = OrderSettlement.builder()
                .order(order)
                .settledBy(order.getWaiter())
                .settledAt(Instant.now())
                .billCents(2_450L)
                .automaticTipCents(50L)
                .manualTipCents(125L)
                .build();
        settlement.getPayments().add(SettlementPayment.builder()
                .settlement(settlement).method(SettlementPaymentMethod.CASH).amountCents(1_000L).build());
        settlement.getPayments().add(SettlementPayment.builder()
                .settlement(settlement).method(SettlementPaymentMethod.CARD).amountCents(1_500L).build());

        settlementRepository.saveAndFlush(settlement);

        var reloaded = settlementRepository.findByOrderId(order.getId()).orElseThrow();
        assertEquals(2_450L, reloaded.getBillCents());
        assertEquals(50L, reloaded.getAutomaticTipCents());
        assertEquals(125L, reloaded.getManualTipCents());
        assertEquals(2, reloaded.getPayments().size());
        assertEquals(SettlementPaymentMethod.CASH, reloaded.getPayments().get(0).getMethod());
        assertEquals(1_500L, reloaded.getPayments().get(1).getAmountCents());

        OrderSettlement duplicate = OrderSettlement.builder()
                .order(order)
                .settledBy(order.getWaiter())
                .settledAt(Instant.now())
                .billCents(2_450L)
                .automaticTipCents(0L)
                .manualTipCents(0L)
                .build();
        assertThrows(DataIntegrityViolationException.class, () -> settlementRepository.saveAndFlush(duplicate));
    }

    @Test
    void orderEditWaitsForTheTableRowLock() throws Exception {
        add(ANA, table5, soup, 1, null);
        Long itemId = itemId(0);
        Long waiterId = table5.getClaimedBy().getId();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch attempted = new CountDownLatch(1);
        AtomicReference<Future<?>> update = new AtomicReference<>();
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                tableRepository.findByIdForUpdate(table5.getId()).orElseThrow();
                update.set(executor.submit(() -> {
                    attempted.countDown();
                    return orderService.updateItem(waiterId, table5.getId(), itemId, 2, null);
                }));
                awaitAttempt(attempted);
                assertThrows(TimeoutException.class, () -> update.get().get(250, TimeUnit.MILLISECONDS));
            });

            assertNotNull(update.get().get(3, TimeUnit.SECONDS));
            assertEquals(2, orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                    .orElseThrow().getItems().get(0).getQuantity());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void tableReleaseWaitsForTheTableRowLock() throws Exception {
        table6.setClaimedBy(table5.getClaimedBy());
        table6.setClaimedAt(Instant.now());
        tableRepository.saveAndFlush(table6);
        Long waiterId = table5.getClaimedBy().getId();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch attempted = new CountDownLatch(1);
        AtomicReference<Future<?>> release = new AtomicReference<>();
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                tableRepository.findByIdForUpdate(table6.getId()).orElseThrow();
                release.set(executor.submit(() -> {
                    attempted.countDown();
                    return tableService.releaseTable(waiterId, table6.getId());
                }));
                awaitAttempt(attempted);
                assertThrows(TimeoutException.class, () -> release.get().get(250, TimeUnit.MILLISECONDS));
            });

            assertNotNull(release.get().get(3, TimeUnit.SECONDS));
            assertNull(tableRepository.findById(table6.getId()).orElseThrow().getClaimedBy());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void settlementClosesOrderReleasesClaimAndAllowsIdenticalRetryWithoutTouchingNewOrder() throws Exception {
        add(ANA, table5, soup, 1, null);
        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA)).andExpect(status().isOk());
        Long orderId = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId();
        String request = settlementRequest(orderId, 2_450,
                "[{\"method\":\"CASH\",\"amountCents\":1000},{\"method\":\"CARD\",\"amountCents\":1000},"
                        + "{\"method\":\"VOUCHER\",\"amountCents\":550}]", 200);

        settle(ANA, table5, request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.billCents").value(2_450))
                .andExpect(jsonPath("$.payments.length()").value(3))
                .andExpect(jsonPath("$.automaticTipCents").value(100))
                .andExpect(jsonPath("$.manualTipCents").value(200))
                .andExpect(jsonPath("$.totalTipCents").value(300))
                .andExpect(jsonPath("$.tipPercentage").value(12.24))
                .andExpect(jsonPath("$.settledAt").exists());

        var closedOrder = orderRepository.findById(orderId).orElseThrow();
        assertEquals(DineInOrderStatus.CLOSED, closedOrder.getStatus());
        assertNotNull(closedOrder.getClosedAt());
        assertNull(tableRepository.findById(table5.getId()).orElseThrow().getClaimedBy());
        assertEquals(1, settlementRepository.count());

        settle(ANA, table5, request).andExpect(status().isOk());
        settle(ANA, table5, settlementRequest(orderId, 2_450,
                        "[{\"method\":\"CASH\",\"amountCents\":1000},{\"method\":\"CARD\",\"amountCents\":1000},"
                                + "{\"method\":\"VOUCHER\",\"amountCents\":550}]", 201))
                .andExpect(status().isConflict());

        tableService.claimTable(dan.getId(), table5.getId());
        add(DAN, table5, salmon, 1, null).andExpect(status().isOk());
        Long nextOrderId = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId();
        assertNotEquals(orderId, nextOrderId);
        settle(ANA, table5, request).andExpect(status().isOk());
        assertEquals(nextOrderId, orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId());
        assertEquals(dan.getId(), tableRepository.findById(table5.getId()).orElseThrow().getClaimedBy().getId());
        assertEquals(1, settlementRepository.count());
    }

    @Test
    void settlementRequiresTheCurrentClaimantAndAnOrderSentToKitchen() throws Exception {
        add(ANA, table5, soup, 1, null);
        Long orderId = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId();
        String request = settlementRequest(orderId, 2_450,
                "[{\"method\":\"CASH\",\"amountCents\":2450}]", 0);

        settle(DAN, table5, request).andExpect(status().isForbidden());
        settle(MANAGER, table5, request).andExpect(status().isForbidden());
        settle(ANA, table5, request).andExpect(status().isBadRequest());
        assertEquals(DineInOrderStatus.OPEN, orderRepository.findById(orderId).orElseThrow().getStatus());
        assertEquals(ana.getId(), table5.getClaimedBy().getId());

        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA)).andExpect(status().isOk());
        settle(ANA, table5, settlementRequest(orderId + 1, 2_450,
                        "[{\"method\":\"CASH\",\"amountCents\":2450}]", 0))
                .andExpect(status().isConflict());
    }

    @Test
    void settlementRejectsStaleTotalsInvalidPaymentsAndUnderpaymentWithoutPartialChanges() throws Exception {
        add(ANA, table5, soup, 1, null);
        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA)).andExpect(status().isOk());
        Long orderId = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId();

        settle(ANA, table5, settlementRequest(orderId, 2_400,
                        "[{\"method\":\"CASH\",\"amountCents\":2500}]", 0))
                .andExpect(status().isConflict());
        settle(ANA, table5, settlementRequest(orderId, 2_450,
                        "[{\"method\":\"CASH\",\"amountCents\":2400}]", 0))
                .andExpect(status().isBadRequest());
        settle(ANA, table5, settlementRequest(orderId, 2_450,
                        "[{\"method\":\"CASH\",\"amountCents\":0}]", 0))
                .andExpect(status().isBadRequest());
        settle(ANA, table5, settlementRequest(orderId, 2_450,
                        "[{\"method\":\"CASH\",\"amountCents\":2450.5}]", 0))
                .andExpect(status().isBadRequest());
        settle(ANA, table5, settlementRequest(orderId, 2_450, "[]", 0))
                .andExpect(status().isBadRequest());

        assertEquals(DineInOrderStatus.OPEN, orderRepository.findById(orderId).orElseThrow().getStatus());
        assertEquals(table5.getClaimedBy().getId(),
                tableRepository.findById(table5.getId()).orElseThrow().getClaimedBy().getId());
        assertEquals(0, settlementRepository.count());
    }

    @Test
    void concurrentIdenticalSettlementRequestsCreateOnlyOneSettlement() throws Exception {
        add(ANA, table5, soup, 1, null);
        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA)).andExpect(status().isOk());
        Long orderId = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId();
        String request = settlementRequest(orderId, 2_450, "[{\"method\":\"CARD\",\"amountCents\":2450}]", 0);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> attempt = () -> {
            ready.countDown();
            if (!start.await(2, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent settlement test did not start");
            }
            return settle(ANA, table5, request).andReturn().getResponse().getStatus();
        };
        try {
            Future<Integer> first = executor.submit(attempt);
            Future<Integer> second = executor.submit(attempt);
            assertTrue(ready.await(2, TimeUnit.SECONDS));
            start.countDown();
            assertEquals(200, first.get(5, TimeUnit.SECONDS));
            assertEquals(200, second.get(5, TimeUnit.SECONDS));
            assertEquals(1, settlementRepository.count());
            assertEquals(DineInOrderStatus.CLOSED, orderRepository.findById(orderId).orElseThrow().getStatus());
            assertNull(tableRepository.findById(table5.getId()).orElseThrow().getClaimedBy());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void settlementOrderAndClaimChangesRollbackTogether() throws Exception {
        add(ANA, table5, soup, 1, null);
        mvc.perform(post(orderUrl(table5) + "/send").header("Authorization", ANA)).andExpect(status().isOk());
        Long orderId = orderRepository.findByTableIdAndStatus(table5.getId(), DineInOrderStatus.OPEN)
                .orElseThrow().getId();
        SettlementPaymentRequest payment = new SettlementPaymentRequest();
        payment.setMethod(SettlementPaymentMethod.CASH);
        payment.setAmountCents(BigDecimal.valueOf(2_450));
        SettlementRequest request = new SettlementRequest();
        request.setOrderId(orderId);
        request.setExpectedBillCents(BigDecimal.valueOf(2_450));
        request.setPayments(List.of(payment));
        request.setManualTipCents(BigDecimal.ZERO);

        assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactionManager)
                .executeWithoutResult(status -> {
                    orderService.settle(ana.getId(), table5.getId(), request);
                    throw new IllegalStateException("Force the enclosing transaction to roll back");
                }));

        assertEquals(DineInOrderStatus.OPEN, orderRepository.findById(orderId).orElseThrow().getStatus());
        assertEquals(ana.getId(), tableRepository.findById(table5.getId()).orElseThrow().getClaimedBy().getId());
        assertEquals(0, settlementRepository.count());
    }

    private void awaitAttempt(CountDownLatch attempted) {
        try {
            assertTrue(attempted.await(2, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
