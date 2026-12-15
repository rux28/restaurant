package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.DietaryTag;
import ro.upt.ssd.restaurant.enums.MenuCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity(name = "menu_items")
@Table(name = "menu_items", schema = "public")
public class MenuItem {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "NAME", nullable = false, length = 100)
    private String name;

    @Column(name = "DESCRIPTION", length = 500)
    private String description;

    @Column(name = "PRICE", nullable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(name = "CATEGORY", nullable = false)
    private MenuCategory category;

    @Builder.Default
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "menu_item_dietary_tags", schema = "public",
            joinColumns = @JoinColumn(name = "MENU_ITEM_ID"))
    @Enumerated(EnumType.STRING)
    @Column(name = "TAG", nullable = false)
    private Set<DietaryTag> dietaryTags = new HashSet<>();

    // Cloudinary URL later; any image URL for now
    @Column(name = "IMAGE_URL", length = 500)
    private String imageUrl;

    // Unavailable items stay on the manager's list but are hidden from clients and can't be ordered (UC-5)
    @Column(name = "AVAILABLE", nullable = false)
    private Boolean available;

    // Deleted items are archived, not removed, so past orders can still point at them
    @Column(name = "ARCHIVED", nullable = false)
    private Boolean archived;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;
}
