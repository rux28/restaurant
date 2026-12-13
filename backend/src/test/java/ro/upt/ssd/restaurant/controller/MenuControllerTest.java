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
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.DietaryTag;
import ro.upt.ssd.restaurant.enums.MenuCategory;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.repository.MenuItemRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class MenuControllerTest {
    private static final String MANAGER = "Bearer token-manager";
    private static final String WAITER = "Bearer token-waiter";

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    private MockMvc mvc;

    private MenuItem soup;

    @BeforeEach
    void setUp() {
        menuItemRepository.deleteAll();
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        userRepository.save(linkedUser("boss@test.com", "uid-manager", Role.MANAGER));
        userRepository.save(linkedUser("waiter@test.com", "uid-waiter", Role.WAITER));
        when(tokenVerifier.verify("token-manager"))
                .thenReturn(new VerifiedToken("uid-manager", "boss@test.com", true, "Boss"));
        when(tokenVerifier.verify("token-waiter"))
                .thenReturn(new VerifiedToken("uid-waiter", "waiter@test.com", true, "Waiter"));

        soup = menuItemRepository.save(MenuItem.builder()
                .name("Fish soup")
                .price(new BigDecimal("24.50"))
                .category(MenuCategory.SOUP)
                .dietaryTags(Set.of(DietaryTag.GLUTEN_FREE))
                .available(true)
                .archived(false)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build());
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
    void nonManager_isForbidden_andAnonymousIsUnauthorized() throws Exception {
        mvc.perform(get("/api/manager/menu").header("Authorization", WAITER))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/manager/menu"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_returnsItems() throws Exception {
        mvc.perform(get("/api/manager/menu").header("Authorization", MANAGER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Fish soup"))
                .andExpect(jsonPath("$[0].price").value(24.5))
                .andExpect(jsonPath("$[0].dietaryTags[0]").value("GLUTEN_FREE"));
    }

    @Test
    void create_addsAvailableItem() throws Exception {
        mvc.perform(post("/api/manager/menu").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"  Grilled salmon ","description":"With lemon","price":59.90,
                                 "category":"MAIN","dietaryTags":["GLUTEN_FREE","DAIRY_FREE"]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Grilled salmon"))
                .andExpect(jsonPath("$.category").value("MAIN"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.dietaryTags.length()").value(2));

        assertThat(menuItemRepository.count()).isEqualTo(2);
    }

    @Test
    void create_rejectsDuplicateName_andInvalidFields() throws Exception {
        mvc.perform(post("/api/manager/menu").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"FISH SOUP\",\"price\":10,\"category\":\"SOUP\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("A menu item with this name already exists"));

        mvc.perform(post("/api/manager/menu").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":0,\"imageUrl\":\"ftp://x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Name is required"))
                .andExpect(jsonPath("$.price").value("Price must be greater than 0"))
                .andExpect(jsonPath("$.category").value("Category is required"))
                .andExpect(jsonPath("$.imageUrl").exists());

        mvc.perform(post("/api/manager/menu").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tea\",\"price\":5,\"category\":\"NOT_A_CATEGORY\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_changesFields_andKeepsOwnName() throws Exception {
        mvc.perform(put("/api/manager/menu/" + soup.getId()).header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fish soup\",\"price\":26,\"category\":\"SOUP\",\"dietaryTags\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(26))
                .andExpect(jsonPath("$.dietaryTags.length()").value(0));
    }

    @Test
    void availability_canBeToggled() throws Exception {
        mvc.perform(patch("/api/manager/menu/" + soup.getId() + "/availability").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        assertThat(menuItemRepository.findById(soup.getId()).orElseThrow().getAvailable()).isFalse();
    }

    @Test
    void delete_archivesItem_andFreesItsName() throws Exception {
        mvc.perform(delete("/api/manager/menu/" + soup.getId()).header("Authorization", MANAGER))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/manager/menu").header("Authorization", MANAGER))
                .andExpect(jsonPath("$.length()").value(0));
        assertThat(menuItemRepository.findById(soup.getId()).orElseThrow().getArchived()).isTrue();

        mvc.perform(delete("/api/manager/menu/" + soup.getId()).header("Authorization", MANAGER))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/manager/menu").header("Authorization", MANAGER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fish soup\",\"price\":25,\"category\":\"SOUP\"}"))
                .andExpect(status().isCreated());
    }
}
