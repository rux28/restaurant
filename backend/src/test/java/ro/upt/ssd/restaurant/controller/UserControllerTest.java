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
import ro.upt.ssd.restaurant.exceptions.InvalidTokenException;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class UserControllerTest {
    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private void tokenFor(String token, String uid, String email, boolean emailVerified) {
        when(tokenVerifier.verify(token)).thenReturn(new VerifiedToken(uid, email, emailVerified, "Test User"));
    }

    private User staff(String email, Role role) {
        return User.builder()
                .email(email)
                .role(role)
                .status(UserStatus.ACTIVE)
                .banned(false)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void noToken_returns401() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidToken_returns401() throws Exception {
        when(tokenVerifier.verify("bad")).thenThrow(new InvalidTokenException("Invalid or expired token", null));

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer bad"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorMessage").value("Invalid or expired token"));
    }

    @Test
    void publicRoutes_needNoToken() throws Exception {
        // The public menu (PublicMenuController) must load without a token, not 401
        mvc.perform(get("/api/public/menu")).andExpect(status().isOk());
    }

    @Test
    void firstLogin_createsClient_andSecondLoginReusesIt() throws Exception {
        tokenFor("token-ana", "uid-ana", "ana@test.com", false);

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@test.com"))
                .andExpect(jsonPath("$.role").value("CLIENT"));
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-ana"))
                .andExpect(status().isOk());

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void disabledUser_returns403() throws Exception {
        User user = staff("dan@test.com", Role.WAITER);
        user.setFirebaseUid("uid-dan");
        user.setStatus(UserStatus.DISABLED);
        userRepository.save(user);
        tokenFor("token-dan", "uid-dan", "dan@test.com", true);

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-dan"))
                .andExpect(status().isForbidden());
    }

    @Test
    void precreatedStaff_isLinkedOnFirstLogin_withVerifiedEmail() throws Exception {
        userRepository.save(staff("waiter@test.com", Role.WAITER));
        tokenFor("token-w", "uid-w", "Waiter@Test.com", true);

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-w"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("WAITER"));

        assertThat(userRepository.findByFirebaseUid("uid-w")).isPresent();
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void precreatedStaff_isNotLinked_withUnverifiedEmail() throws Exception {
        userRepository.save(staff("manager@test.com", Role.MANAGER));
        tokenFor("token-fake", "uid-fake", "manager@test.com", false);

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer token-fake"))
                .andExpect(status().isForbidden());

        assertThat(userRepository.findByFirebaseUid("uid-fake")).isEmpty();
    }

    @Test
    void updateMe_savesPhone_rejectsBadPhone_andIgnoresRole() throws Exception {
        tokenFor("token-ana", "uid-ana", "ana@test.com", true);

        mvc.perform(put("/api/users/me").header("Authorization", "Bearer token-ana")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ana\",\"phoneNumber\":\"0712345678\",\"role\":\"MANAGER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("0712345678"))
                .andExpect(jsonPath("$.role").value("CLIENT"));

        mvc.perform(put("/api/users/me").header("Authorization", "Bearer token-ana")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"call me\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.phoneNumber").value("Wrong phone number format"));
    }
}
