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
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.ReservationStatus;
import ro.upt.ssd.restaurant.enums.Role;
import ro.upt.ssd.restaurant.enums.TableArea;
import ro.upt.ssd.restaurant.enums.UserStatus;
import ro.upt.ssd.restaurant.repository.ReservationRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.security.TokenVerifier;
import ro.upt.ssd.restaurant.security.VerifiedToken;
import ro.upt.ssd.restaurant.service.EmailService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class ReservationControllerTest {
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");
    private static final String ANA = "Bearer token-ana";
    private static final String BOB = "Bearer token-bob";
    private static final String CEZAR = "Bearer token-cezar";
    private static final String BANNED = "Bearer token-banned";
    private static final String WAITER = "Bearer token-waiter";
    private static final String MANAGER = "Bearer token-manager";

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    private MockMvc mvc;

    private User ana;

    private RestaurantTable twoSeater;

    // A few days ahead, so every slot is in the future whenever the tests run
    private final LocalDate day = LocalDate.now(ZONE).plusDays(3);

    @BeforeEach
    void setUp() {
        reservationRepository.deleteAll();
        tableRepository.deleteAll();
        userRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        ana = userRepository.save(user("ana@test.com", "uid-ana", "Ana", Role.CLIENT, false));
        userRepository.save(user("bob@test.com", "uid-bob", "Bob", Role.CLIENT, false));
        userRepository.save(user("cezar@test.com", "uid-cezar", "Cezar", Role.CLIENT, false));
        userRepository.save(user("banned@test.com", "uid-banned", "Banned", Role.CLIENT, true));
        userRepository.save(user("waiter@test.com", "uid-waiter", "Wally", Role.WAITER, false));
        userRepository.save(user("boss@test.com", "uid-manager", "Boss", Role.MANAGER, false));
        token("token-ana", "uid-ana", "ana@test.com");
        token("token-bob", "uid-bob", "bob@test.com");
        token("token-cezar", "uid-cezar", "cezar@test.com");
        token("token-banned", "uid-banned", "banned@test.com");
        token("token-waiter", "uid-waiter", "waiter@test.com");
        token("token-manager", "uid-manager", "boss@test.com");

        twoSeater = tableRepository.save(table(1, 2));
        tableRepository.save(table(2, 4));
    }

    // Other test classes delete all users and tables; reservations would block that
    @AfterEach
    void tearDown() {
        reservationRepository.deleteAll();
        tableRepository.deleteAll();
    }

    private User user(String email, String uid, String name, Role role, boolean banned) {
        return User.builder().email(email).firebaseUid(uid).name(name).role(role)
                .status(UserStatus.ACTIVE).banned(banned).createdAt(Instant.now()).build();
    }

    private void token(String token, String uid, String email) {
        when(tokenVerifier.verify(token)).thenReturn(new VerifiedToken(uid, email, true, null));
    }

    private RestaurantTable table(int number, int seats) {
        return RestaurantTable.builder().number(number).seats(seats).area(TableArea.INDOOR)
                .archived(false).createdAt(Instant.now()).build();
    }

    private ResultActions book(String who, LocalDate date, String time, int partySize) throws Exception {
        return mvc.perform(post("/api/reservations").header("Authorization", who)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"" + date + "\",\"time\":\"" + time + "\",\"partySize\":" + partySize
                        + ",\"notes\":\"Window seat\"}"));
    }

    private ResultActions availability(int partySize) throws Exception {
        return mvc.perform(get("/api/reservations/availability").header("Authorization", ANA)
                .param("date", day.toString()).param("partySize", String.valueOf(partySize)));
    }

    @Test
    void reservations_needLogin() throws Exception {
        mvc.perform(get("/api/reservations/availability").param("date", day.toString()).param("partySize", "2"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void availability_listsEverySlot_fromOpeningToLastStart() throws Exception {
        availability(2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").value(19))
                .andExpect(jsonPath("$.slots[0].time").value("12:00"))
                .andExpect(jsonPath("$.slots[18].time").value("21:00"))
                .andExpect(jsonPath("$.slots[0].available").value(true));
    }

    @Test
    void availability_rejectsPartyTooBigForAnyTable_andPastDates() throws Exception {
        availability(5)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value("We don't have a table for 5 people. Please call the restaurant."));

        mvc.perform(get("/api/reservations/availability").header("Authorization", ANA)
                        .param("date", LocalDate.now(ZONE).minusDays(1).toString()).param("partySize", "2"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void book_givesSmallestFittingTable_andSendsConfirmationEmail() throws Exception {
        book(ANA, day, "19:00", 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tableNumber").value(1))
                .andExpect(jsonPath("$.time").value("19:00"))
                .andExpect(jsonPath("$.endTime").value("21:00"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.upcoming").value(true))
                .andExpect(jsonPath("$.notes").value("Window seat"));

        verify(emailService).send(eq("ana@test.com"), eq("Your reservation is confirmed"), contains("Time: 19:00"));
    }

    @Test
    void fullSlot_isRefusedWithSuggestions_andShownUnavailable() throws Exception {
        book(ANA, day, "19:00", 2).andExpect(jsonPath("$.tableNumber").value(1));
        book(BOB, day, "19:30", 2).andExpect(jsonPath("$.tableNumber").value(2));

        book(CEZAR, day, "19:00", 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage", containsString("No table for 2 is free at 19:00. Free times that day:")));

        // Table 1 is taken 19:00-21:00, table 2 19:30-21:30
        availability(2)
                .andExpect(jsonPath("$.slots[?(@.time == '19:00')].available").value(false))
                .andExpect(jsonPath("$.slots[?(@.time == '18:00')].available").value(false))
                .andExpect(jsonPath("$.slots[?(@.time == '17:30')].available").value(true))
                .andExpect(jsonPath("$.slots[?(@.time == '21:00')].available").value(true));

        // A party of 4 only fits table 2
        availability(4)
                .andExpect(jsonPath("$.slots[?(@.time == '21:00')].available").value(false))
                .andExpect(jsonPath("$.slots[?(@.time == '17:30')].available").value(true));
    }

    @Test
    void book_rejectsDoubleBooking_offGridTimes_andBannedClients() throws Exception {
        book(ANA, day, "19:00", 2).andExpect(status().isCreated());
        book(ANA, day, "20:00", 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("You already have a reservation at that time"));

        book(BOB, day, "19:10", 2)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value("Please pick one of the offered times"));
        book(BOB, day, "23:00", 2).andExpect(status().isBadRequest());

        book(BANNED, day, "13:00", 2).andExpect(status().isForbidden());

        mvc.perform(post("/api/reservations").header("Authorization", BOB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"partySize\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.date").value("Date is required"))
                .andExpect(jsonPath("$.partySize").value("Party size must be at least 1"));
    }

    @Test
    void mine_andCancel_freeTheTable() throws Exception {
        book(ANA, day, "19:00", 2).andExpect(status().isCreated());
        book(BOB, day, "19:00", 2).andExpect(status().isCreated());
        Long anaReservation = reservationRepository.findByUserIdOrderByStartTimeDesc(ana.getId()).getFirst().getId();

        mvc.perform(get("/api/reservations/mine").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].upcoming").value(true));

        // Not Bob's to cancel
        mvc.perform(post("/api/reservations/" + anaReservation + "/cancel").header("Authorization", BOB))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/reservations/" + anaReservation + "/cancel").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.upcoming").value(false));
        verify(emailService).send(eq("ana@test.com"), eq("Your reservation was cancelled"), contains("19:00"));

        mvc.perform(post("/api/reservations/" + anaReservation + "/cancel").header("Authorization", ANA))
                .andExpect(status().isBadRequest());

        // The table Ana had is free again
        book(CEZAR, day, "19:00", 2).andExpect(status().isCreated());
    }

    @Test
    void staffList_showsTheDaysBookings_toWaitersAndManagersOnly() throws Exception {
        book(ANA, day, "19:00", 2);
        book(BOB, day, "12:30", 3);

        mvc.perform(get("/api/waiter/reservations").header("Authorization", WAITER).param("date", day.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].time").value("12:30"))
                .andExpect(jsonPath("$[0].guestName").value("Bob"))
                .andExpect(jsonPath("$[1].guestEmail").value("ana@test.com"));

        mvc.perform(get("/api/waiter/reservations").header("Authorization", MANAGER).param("date", day.toString()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/waiter/reservations").header("Authorization", ANA))
                .andExpect(status().isForbidden());
    }

    @Test
    void floorPlan_marksTableReserved_andItCantBeDeleted() throws Exception {
        LocalDateTime soon = LocalDateTime.now(ZONE).plusMinutes(10).withSecond(0).withNano(0);
        reservationRepository.save(Reservation.builder()
                .user(ana).table(twoSeater).startTime(soon).endTime(soon.plusHours(2)).partySize(2)
                .status(ReservationStatus.CONFIRMED).createdAt(Instant.now()).build());

        mvc.perform(get("/api/waiter/tables").header("Authorization", WAITER))
                .andExpect(jsonPath("$[?(@.number == 1)].status").value("RESERVED"))
                .andExpect(jsonPath("$[?(@.number == 1)].reservationGuestName").value("Ana"))
                .andExpect(jsonPath("$[?(@.number == 2)].status").value("FREE"));

        mvc.perform(delete("/api/manager/tables/" + twoSeater.getId()).header("Authorization", MANAGER))
                .andExpect(status().isConflict());
    }
}
