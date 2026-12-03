package ro.upt.ssd.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.UserStatus;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
@Entity(name = "USERS")
@Table(name = "USERS", schema = "public")
public class User {
    @Id
    @Column(name = "ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "FIREBASE_UID", unique = true)
    private String firebaseUid;

    @Column(name = "EMAIL", unique = true, nullable = false)
    private String email;

    @Column(name = "NAME")
    private String name;

    @Column(name = "PHONE_NUMBER")
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "ROLE", nullable = false)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false)
    private UserStatus status;

    @Column(name = "BANNED", nullable = false)
    private Boolean banned;

    @Column(name = "BAN_REASON")
    private String banReason;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;
}
