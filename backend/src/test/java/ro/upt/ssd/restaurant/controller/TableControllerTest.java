package ro.upt.ssd.restaurant.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.TableArea;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class TableControllerTest {
    private static final String MANAGER = "Bearer token-manager";
    private static final String ANA = "Bearer token-ana";
    private static final String DAN = "Bearer token-dan";
    private static final String CLIENT = "Bearer token-client";

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    private MockMvc mvc;

    private User ana;

    private RestaurantTable table5;

    @BeforeEach
    void setUp() {
        tableRepository.deleteAll();
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        userRepository.save(user("boss@test.com", "uid-manager", "Boss", Role.MANAGER));
        ana = userRepository.save(user("ana@test.com", "uid-ana", "Ana", Role.WAITER));
        userRepository.save(user("dan@test.com", "uid-dan", "Dan", Role.WAITER));
        userRepository.save(user("client@test.com", "uid-client", null, Role.CLIENT));
        token("token-manager", "uid-manager", "boss@test.com");
        token("token-ana", "uid-ana", "ana@test.com");
        token("token-dan", "uid-dan", "dan@test.com");
        token("token-client", "uid-client", "client@test.com");

        table5 = tableRepository.save(table(5, 4, TableArea.INDOOR));
        tableRepository.save(table(12, 2, TableArea.TERRACE));
        tableRepository.save(table(2, 6, TableArea.INDOOR));
    }

    // Other test classes delete all users; a claimed table would block that
    @AfterEach
    void tearDown() {
        tableRepository.deleteAll();
    }

    private User user(String email, String uid, String name, Role role) {
        return User.builder().email(email).firebaseUid(uid).name(name).role(role)
                .status(UserStatus.ACTIVE).banned(false).createdAt(Instant.now()).build();
    }

    private void token(String token, String uid, String email) {
        when(tokenVerifier.verify(token)).thenReturn(new VerifiedToken(uid, email, true, null));
    }

    private RestaurantTable table(int number, int seats, TableArea area) {
        return RestaurantTable.builder().number(number).seats(seats).area(area)
                .archived(false).createdAt(Instant.now()).build();
    }

    // --- Manager: table management ---

    @Test
    void management_isManagerOnly() throws Exception {
        mvc.perform(get("/api/manager/tables").header("Authorization", ANA)).andExpect(status().isForbidden());
        mvc.perform(get("/api/manager/tables")).andExpect(status().isUnauthorized());
    }

    @Test
    void list_isSortedByAreaThenNumber() throws Exception {
        mvc.perform(get("/api/manager/tables").header("Authorization", MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].number").value(2))
                .andExpect(jsonPath("$[1].number").value(5))
                .andExpect(jsonPath("$[2].number").value(12))
                .andExpect(jsonPath("$[0].status").value("FREE"));
    }

    @Test
    void create_update_andRejectDuplicatesAndBadValues() throws Exception {
        mvc.perform(post("/api/manager/tables").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":7,\"seats\":4,\"area\":\"BAR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(7))
                .andExpect(jsonPath("$.status").value("FREE"));

        mvc.perform(post("/api/manager/tables").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":5,\"seats\":2,\"area\":\"BAR\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("Table 5 already exists"));

        mvc.perform(post("/api/manager/tables").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":0,\"seats\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.number").exists())
                .andExpect(jsonPath("$.seats").exists())
                .andExpect(jsonPath("$.area").value("Area is required"));

        mvc.perform(put("/api/manager/tables/" + table5.getId()).header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":5,\"seats\":8,\"area\":\"TERRACE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats").value(8))
                .andExpect(jsonPath("$.area").value("TERRACE"));
    }

    @Test
    void delete_archives_butNotWhileClaimed() throws Exception {
        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/claim").header("Authorization", ANA))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/manager/tables/" + table5.getId()).header("Authorization", MANAGER))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/manager/tables/" + table5.getId() + "/release").header("Authorization", MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FREE"));
        mvc.perform(delete("/api/manager/tables/" + table5.getId()).header("Authorization", MANAGER))
                .andExpect(status().isNoContent());

        assertThat(tableRepository.findById(table5.getId()).orElseThrow().getArchived()).isTrue();
        mvc.perform(get("/api/waiter/tables").header("Authorization", ANA))
                .andExpect(jsonPath("$.length()").value(2));
        // Number 5 is free to reuse
        mvc.perform(post("/api/manager/tables").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":5,\"seats\":2,\"area\":\"BAR\"}"))
                .andExpect(status().isCreated());
    }

    // --- Waiter: floor plan (UC-4) ---

    @Test
    void floorPlan_isForWaitersAndManagers_notClients() throws Exception {
        mvc.perform(get("/api/waiter/tables").header("Authorization", ANA)).andExpect(status().isOk());
        mvc.perform(get("/api/waiter/tables").header("Authorization", MANAGER)).andExpect(status().isOk());
        mvc.perform(get("/api/waiter/tables").header("Authorization", CLIENT)).andExpect(status().isForbidden());
    }

    @Test
    void claim_assignsTable_andOtherWaiterIsRefusedWithOwnerName() throws Exception {
        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/claim").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLAIMED"))
                .andExpect(jsonPath("$.claimedById").value(ana.getId()))
                .andExpect(jsonPath("$.claimedByName").value("Ana"));

        // Claiming your own table again is harmless
        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/claim").header("Authorization", ANA))
                .andExpect(status().isOk());

        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/claim").header("Authorization", DAN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("Table 5 is already claimed by Ana"));

        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/release").header("Authorization", DAN))
                .andExpect(status().isConflict());
    }

    @Test
    void release_freesTable_forOthers() throws Exception {
        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/claim").header("Authorization", ANA));
        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/release").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FREE"))
                .andExpect(jsonPath("$.claimedByName").doesNotExist());

        mvc.perform(post("/api/waiter/tables/" + table5.getId() + "/claim").header("Authorization", DAN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimedByName").value("Dan"));
    }

    @Test
    void claim_unknownTable_isNotFound() throws Exception {
        mvc.perform(post("/api/waiter/tables/999999/claim").header("Authorization", ANA))
                .andExpect(status().isNotFound());
    }
}
