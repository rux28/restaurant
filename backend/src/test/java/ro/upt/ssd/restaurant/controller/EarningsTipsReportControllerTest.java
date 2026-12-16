package ro.upt.ssd.restaurant.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.entity.OrderSettlement;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.SettlementPayment;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.SettlementPaymentMethod;
import ro.upt.ssd.restaurant.enums.TableArea;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.repository.DineInOrderRepository;
import ro.upt.ssd.restaurant.repository.OrderSettlementRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class EarningsTipsReportControllerTest {
    private static final String MANAGER = "Bearer token-manager";
    private static final String ANA = "Bearer token-ana";
    private static final String DAN = "Bearer token-dan";
    private static final String REPORT_URL = "/api/manager/reports/earnings-tips";

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private DineInOrderRepository orderRepository;

    @Autowired
    private OrderSettlementRepository settlementRepository;

    private MockMvc mvc;
    private User ana;
    private User dan;
    private final AtomicInteger tableNumber = new AtomicInteger(100);

    @BeforeEach
    void setUp() {
        cleanUp();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        userRepository.save(user("boss@test.com", "uid-manager", "Boss", Role.MANAGER));
        ana = userRepository.save(user("ana@test.com", "uid-ana", "Ana", Role.WAITER));
        dan = userRepository.save(user("dan@test.com", "uid-dan", "Dan", Role.WAITER));
        token("token-manager", "uid-manager", "boss@test.com");
        token("token-ana", "uid-ana", "ana@test.com");
        token("token-dan", "uid-dan", "dan@test.com");
    }

    @AfterEach
    void cleanUp() {
        settlementRepository.deleteAll();
        orderRepository.deleteAll();
        tableRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void managerReportGroupsSettlementSalesAndTipsBySettlingStaffForInclusiveRestaurantDates() throws Exception {
        addSettlement(ana, "2024-03-30T22:00:00Z", 1_000, 100, 25,
                payment(SettlementPaymentMethod.CASH, 600), payment(SettlementPaymentMethod.CARD, 500));
        addSettlement(ana, "2024-03-31T20:59:59Z", 3_000, 0, 50,
                payment(SettlementPaymentMethod.CASH, 3_000));
        addSettlement(dan, "2024-03-31T12:00:00Z", 2_000, 20, 80,
                payment(SettlementPaymentMethod.CARD, 1_200), payment(SettlementPaymentMethod.VOUCHER, 820));
        addSettlement(ana, "2024-03-30T21:59:59Z", 800, 0, 0);
        addSettlement(dan, "2024-03-31T21:00:00Z", 900, 0, 0);

        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "2024-03-31").param("endDate", "2024-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value("2024-03-31"))
                .andExpect(jsonPath("$.endDate").value("2024-03-31"))
                .andExpect(jsonPath("$.totalSalesCents").value(6_000))
                .andExpect(jsonPath("$.totalTipsCents").value(275))
                .andExpect(jsonPath("$.totalPaymentsReceivedCents").value(6_275))
                .andExpect(jsonPath("$.settlementCount").value(3))
                .andExpect(jsonPath("$.tippedSettlementCount").value(3))
                .andExpect(jsonPath("$.staff.length()").value(2))
                .andExpect(jsonPath("$.staff[0].staffId").value(ana.getId()))
                .andExpect(jsonPath("$.staff[0].staffName").value("Ana"))
                .andExpect(jsonPath("$.staff[0].salesCents").value(4_000))
                .andExpect(jsonPath("$.staff[0].tipsCents").value(175))
                .andExpect(jsonPath("$.staff[1].staffId").value(dan.getId()))
                .andExpect(jsonPath("$.staff[1].staffName").value("Dan"))
                .andExpect(jsonPath("$.staff[1].salesCents").value(2_000))
                .andExpect(jsonPath("$.staff[1].tipsCents").value(100))
                .andExpect(jsonPath("$.paymentMethods.length()").value(3))
                .andExpect(jsonPath("$.paymentMethods[0].method").value("CASH"))
                .andExpect(jsonPath("$.paymentMethods[0].amountCents").value(3_600))
                .andExpect(jsonPath("$.paymentMethods[1].method").value("CARD"))
                .andExpect(jsonPath("$.paymentMethods[1].amountCents").value(1_700))
                .andExpect(jsonPath("$.paymentMethods[2].method").value("VOUCHER"))
                .andExpect(jsonPath("$.paymentMethods[2].amountCents").value(820));
    }

    @Test
    void settlementCountsIncludeUntippedOrdersAndDoNotMultiplySplitPayments() throws Exception {
        addSettlement(ana, "2024-03-31T10:00:00Z", 1_000, 50, 0,
                payment(SettlementPaymentMethod.CARD, 1_050));
        addSettlement(dan, "2024-03-31T11:00:00Z", 2_000, 0, 100,
                payment(SettlementPaymentMethod.CASH, 1_000), payment(SettlementPaymentMethod.CARD, 1_100));
        addSettlement(ana, "2024-03-31T12:00:00Z", 1_500, 0, 0,
                payment(SettlementPaymentMethod.CASH, 1_500));

        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "2024-03-31").param("endDate", "2024-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementCount").value(3))
                .andExpect(jsonPath("$.tippedSettlementCount").value(2))
                .andExpect(jsonPath("$.totalSalesCents").value(4_500))
                .andExpect(jsonPath("$.totalTipsCents").value(150));
    }

    @Test
    void nonManagerCannotReadTheReport() throws Exception {
        mvc.perform(get(REPORT_URL).header("Authorization", ANA)
                        .param("startDate", "2024-03-31").param("endDate", "2024-03-31"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserCannotReadTheReport() throws Exception {
        mvc.perform(get(REPORT_URL)
                        .param("startDate", "2024-03-31").param("endDate", "2024-03-31"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reversedDateRangeIsRejected() throws Exception {
        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "2024-04-01").param("endDate", "2024-03-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value("Start date must be on or before end date"));
    }

    @Test
    void malformedDateIsRejected() throws Exception {
        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "not-a-date").param("endDate", "2024-03-31"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingDateIsRejected() throws Exception {
        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "2024-03-31"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unrepresentableDateRangeIsRejected() throws Exception {
        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "+999999999-12-31").param("endDate", "+999999999-12-31"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyPeriodReturnsZeroTotalsAndNoStaffRows() throws Exception {
        mvc.perform(get(REPORT_URL).header("Authorization", MANAGER)
                        .param("startDate", "2024-03-31").param("endDate", "2024-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSalesCents").value(0))
                .andExpect(jsonPath("$.totalTipsCents").value(0))
                .andExpect(jsonPath("$.totalPaymentsReceivedCents").value(0))
                .andExpect(jsonPath("$.settlementCount").value(0))
                .andExpect(jsonPath("$.tippedSettlementCount").value(0))
                .andExpect(jsonPath("$.staff.length()").value(0))
                .andExpect(jsonPath("$.paymentMethods.length()").value(0));
    }

    private void addSettlement(User staff, String settledAt, long billCents, long automaticTipCents,
                               long manualTipCents, PaymentInput... payments) {
        Instant settledAtInstant = Instant.parse(settledAt);
        RestaurantTable table = tableRepository.save(RestaurantTable.builder()
                .number(tableNumber.getAndIncrement()).seats(2).area(TableArea.INDOOR)
                .claimedBy(staff).claimedAt(settledAtInstant.minusSeconds(10_800))
                .archived(false).createdAt(settledAtInstant.minusSeconds(10_800)).build());
        DineInOrder order = orderRepository.save(DineInOrder.builder()
                .table(table).waiter(staff).status(DineInOrderStatus.CLOSED)
                .openedAt(settledAtInstant.minusSeconds(7_200)).closedAt(settledAtInstant).build());
        OrderSettlement settlement = OrderSettlement.builder()
                .order(order).settledBy(staff).settledAt(settledAtInstant)
                .billCents(billCents).automaticTipCents(automaticTipCents).manualTipCents(manualTipCents).build();
        for (PaymentInput payment : payments) {
            settlement.getPayments().add(SettlementPayment.builder()
                    .settlement(settlement).method(payment.method()).amountCents(payment.amountCents()).build());
        }
        settlementRepository.saveAndFlush(settlement);
    }

    private PaymentInput payment(SettlementPaymentMethod method, long amountCents) {
        return new PaymentInput(method, amountCents);
    }

    private record PaymentInput(SettlementPaymentMethod method, long amountCents) {
    }

    private User user(String email, String uid, String name, Role role) {
        return User.builder().email(email).firebaseUid(uid).name(name).role(role)
                .status(UserStatus.ACTIVE).banned(false).createdAt(Instant.now()).build();
    }

    private void token(String token, String uid, String email) {
        when(tokenVerifier.verify(token)).thenReturn(new VerifiedToken(uid, email, true, null));
    }
}