package ro.upt.ssd.restaurant.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.MenuCategory;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.TableArea;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.repository.DineInOrderRepository;
import ro.upt.ssd.restaurant.repository.MenuItemRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;

import java.math.BigDecimal;
import java.time.Instant;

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

    private MockMvc mvc;

    private RestaurantTable table5;

    private RestaurantTable table6;

    private MenuItem soup;

    private MenuItem salmon;

    private MenuItem cake;

    @BeforeEach
    void setUp() {
        cleanUp();
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        userRepository.save(user("boss@test.com", "uid-manager", "Boss", Role.MANAGER));
        User ana = userRepository.save(user("ana@test.com", "uid-ana", "Ana", Role.WAITER));
        userRepository.save(user("dan@test.com", "uid-dan", "Dan", Role.WAITER));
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

    private ResultActions add(String who, RestaurantTable table, MenuItem item, int quantity, String notes) throws Exception {
        String notesJson = notes == null ? "null" : "\"" + notes + "\"";
        return mvc.perform(post(orderUrl(table) + "/items").header("Authorization", who)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"menuItemId\":" + item.getId() + ",\"quantity\":" + quantity + ",\"notes\":" + notesJson + "}"));
    }

    private Long itemId(int index) {
        return orderRepository.findAll().getFirst().getItems().get(index).getId();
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
}
