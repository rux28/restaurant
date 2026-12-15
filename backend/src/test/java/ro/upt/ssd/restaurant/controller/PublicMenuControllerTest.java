package ro.upt.ssd.restaurant.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ro.upt.ssd.restaurant.entity.MenuItem;
import ro.upt.ssd.restaurant.enums.DietaryTag;
import ro.upt.ssd.restaurant.enums.MenuCategory;
import ro.upt.ssd.restaurant.repository.MenuItemRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class PublicMenuControllerTest {
    @MockitoBean
    private TokenVerifier tokenVerifier;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private MenuItemRepository menuItemRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        menuItemRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        menuItemRepository.save(item("Papanasi", MenuCategory.DESSERT, true, false, Set.of(DietaryTag.VEGETARIAN)));
        menuItemRepository.save(item("Fish soup", MenuCategory.SOUP, true, false, Set.of(DietaryTag.GLUTEN_FREE)));
        menuItemRepository.save(item("Beef burger", MenuCategory.MAIN, true, false, Set.of()));
        menuItemRepository.save(item("Sold out cake", MenuCategory.DESSERT, false, false, Set.of()));
        menuItemRepository.save(item("Old dish", MenuCategory.MAIN, true, true, Set.of()));
    }

    private MenuItem item(String name, MenuCategory category, boolean available, boolean archived, Set<DietaryTag> tags) {
        return MenuItem.builder()
                .name(name)
                .description(name + " description")
                .price(new BigDecimal("20.00"))
                .category(category)
                .dietaryTags(tags)
                .available(available)
                .archived(archived)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    void anonymousCanBrowse_onlyVisibleItems_inMenuOrder() throws Exception {
        mvc.perform(get("/api/public/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Fish soup"))
                .andExpect(jsonPath("$[1].name").value("Beef burger"))
                .andExpect(jsonPath("$[2].name").value("Papanasi"))
                .andExpect(jsonPath("$[2].dietaryTags[0]").value("VEGETARIAN"))
                .andExpect(jsonPath("$[0].available").doesNotExist())
                .andExpect(jsonPath("$[0].createdAt").doesNotExist());
    }

    @Test
    void emptyMenu_returnsEmptyList() throws Exception {
        menuItemRepository.deleteAll();
        mvc.perform(get("/api/public/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
