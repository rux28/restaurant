package ro.upt.ssd.restaurant.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;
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
public class StaffControllerTest {
    private static final String MANAGER = "Bearer token-manager";
    private static final String WAITER = "Bearer token-waiter";

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mvc;

    private User manager;

    private User waiter;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        manager = userRepository.save(linkedUser("boss@test.com", "uid-manager", Role.MANAGER));
        waiter = userRepository.save(linkedUser("waiter@test.com", "uid-waiter", Role.WAITER));
        userRepository.save(linkedUser("client@test.com", "uid-client", Role.CLIENT));

        when(tokenVerifier.verify("token-manager"))
                .thenReturn(new VerifiedToken("uid-manager", "boss@test.com", true, "Boss"));
        when(tokenVerifier.verify("token-waiter"))
                .thenReturn(new VerifiedToken("uid-waiter", "waiter@test.com", true, "Waiter"));
    }

    private User linkedUser(String email, String uid, Role role) {
        return User.builder()
                .email(email)
                .firebaseUid(uid)
                .role(role)
                .status(UserStatus.ACTIVE)
                .banned(false)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void nonManager_isForbidden() throws Exception {
        mvc.perform(get("/api/manager/staff").header("Authorization", WAITER))
                .andExpect(status().isForbidden());
    }

    @Test
    void list_returnsStaffOnly() throws Exception {
        mvc.perform(get("/api/manager/staff").header("Authorization", MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.email == 'client@test.com')]").isEmpty());
    }

    @Test
    void create_addsPendingStaff_andThenTheyCanLinkOnFirstLogin() throws Exception {
        mvc.perform(post("/api/manager/staff").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"New.Waiter@Test.com\",\"name\":\"Ion\",\"role\":\"WAITER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new.waiter@test.com"))
                .andExpect(jsonPath("$.role").value("WAITER"))
                .andExpect(jsonPath("$.linked").value(false));

        when(tokenVerifier.verify("token-new"))
                .thenReturn(new VerifiedToken("uid-new", "new.waiter@test.com", true, "Ion"));
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-new"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("WAITER"));
    }

    @Test
    void create_rejectsUsedEmail_clientRole_andBadEmail() throws Exception {
        mvc.perform(post("/api/manager/staff").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"CLIENT@test.com\",\"role\":\"WAITER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("Email already in use"));

        mvc.perform(post("/api/manager/staff").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"someone@test.com\",\"role\":\"CLIENT\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/manager/staff").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"role\":\"WAITER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.email").value("Wrong email format"));
    }

    @Test
    void changeRole_promotesWaiter_andTakesEffectOnNextRequest() throws Exception {
        mvc.perform(patch("/api/manager/staff/" + waiter.getId() + "/role").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"MANAGER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"));

        mvc.perform(get("/api/manager/staff").header("Authorization", WAITER))
                .andExpect(status().isOk());
    }

    @Test
    void manager_cannotChangeOwnRole_orDisableSelf() throws Exception {
        mvc.perform(patch("/api/manager/staff/" + manager.getId() + "/role").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"WAITER\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/manager/staff/" + manager.getId() + "/status").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isBadRequest());

        assertThat(userRepository.findById(manager.getId()).orElseThrow().getRole()).isEqualTo(Role.MANAGER);
    }

    @Test
    void disable_blocksLogin_andClientsAreNotStaff() throws Exception {
        mvc.perform(patch("/api/manager/staff/" + waiter.getId() + "/status").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));

        mvc.perform(get("/api/users/me").header("Authorization", WAITER))
                .andExpect(status().isForbidden());

        Long clientId = userRepository.findByEmailIgnoreCase("client@test.com").orElseThrow().getId();
        mvc.perform(patch("/api/manager/staff/" + clientId + "/role").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"WAITER\"}"))
                .andExpect(status().isNotFound());
    }
}