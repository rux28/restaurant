package ro.upt.ssd.restaurant.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.dto.TableRequest;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;
import ro.upt.ssd.restaurant.enums.ReservationStatus;
import ro.upt.ssd.restaurant.exceptions.ConflictException;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.repository.DineInOrderRepository;
import ro.upt.ssd.restaurant.repository.ReservationRepository;
import ro.upt.ssd.restaurant.repository.RestaurantTableRepository;
import ro.upt.ssd.restaurant.repository.UserRepository;
import ro.upt.ssd.restaurant.service.TableService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

@Service
public class TableServiceImpl implements TableService {
    private static final Comparator<RestaurantTable> FLOOR_ORDER = Comparator
            .comparing(RestaurantTable::getArea)
            .thenComparing(RestaurantTable::getNumber);

    // A table shows as RESERVED from this long before the booking starts until it ends
    private static final Duration RESERVED_AHEAD = Duration.ofMinutes(30);

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private DineInOrderRepository orderRepository;

    @Autowired
    private Clock clock;

    @Override
    public List<RestaurantTable> getAllTables() {
        return tableRepository.findByArchivedFalse().stream().sorted(FLOOR_ORDER).toList();
    }

    @Override
    public Map<Long, Reservation> getCurrentReservations() {
        LocalDateTime now = LocalDateTime.now(clock);
        BinaryOperator<Reservation> earliest = (a, b) -> a.getStartTime().isBefore(b.getStartTime()) ? a : b;
        return reservationRepository.findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        ReservationStatus.CONFIRMED, now.plus(RESERVED_AHEAD), now).stream()
                .collect(Collectors.toMap(r -> r.getTable().getId(), r -> r, earliest));
    }

    @Override
    public Set<Long> getOccupiedTableIds() {
        return new HashSet<>(orderRepository.findTableIdsByStatus(DineInOrderStatus.OPEN));
    }

    @Override
    @Transactional
    public RestaurantTable createTable(TableRequest request) {
        if (tableRepository.existsByNumberAndArchivedFalse(request.getNumber())) {
            throw new ConflictException("Table " + request.getNumber() + " already exists");
        }
        RestaurantTable table = RestaurantTable.builder()
                .number(request.getNumber())
                .seats(request.getSeats())
                .area(request.getArea())
                .archived(false)
                .createdAt(Instant.now())
                .build();
        return tableRepository.save(table);
    }

    @Override
    @Transactional
    public RestaurantTable updateTable(Long id, TableRequest request) {
        RestaurantTable table = lockTable(id);
        if (tableRepository.existsByNumberAndArchivedFalseAndIdNot(request.getNumber(), id)) {
            throw new ConflictException("Table " + request.getNumber() + " already exists");
        }
        table.setNumber(request.getNumber());
        table.setSeats(request.getSeats());
        table.setArea(request.getArea());
        return tableRepository.save(table);
    }

    @Override
    @Transactional
    public void deleteTable(Long id) {
        RestaurantTable table = lockTable(id);
        if (table.getClaimedBy() != null) {
            throw new ConflictException("Table " + table.getNumber() + " is claimed by "
                    + TableMapper.displayName(table.getClaimedBy()) + ". Release it first.");
        }
        requireNoOpenOrder(table, "deleting");
        if (reservationRepository.existsByTableIdAndStatusAndEndTimeGreaterThan(
                id, ReservationStatus.CONFIRMED, LocalDateTime.now(clock))) {
            throw new ConflictException("Table " + table.getNumber()
                    + " has upcoming reservations. They must be cancelled first.");
        }
        table.setArchived(true);
        tableRepository.save(table);
    }

    @Override
    @Transactional
    public RestaurantTable claimTable(Long waiterId, Long tableId) {
        RestaurantTable table = lockTable(tableId);
        User owner = table.getClaimedBy();
        if (owner != null) {
            if (owner.getId().equals(waiterId)) {
                return table; // already theirs
            }
            throw new ConflictException("Table " + table.getNumber() + " is already claimed by "
                    + TableMapper.displayName(owner));
        }
        table.setClaimedBy(userRepository.getReferenceById(waiterId));
        table.setClaimedAt(Instant.now());
        return tableRepository.saveAndFlush(table);
    }

    @Override
    @Transactional
    public RestaurantTable releaseTable(Long waiterId, Long tableId) {
        RestaurantTable table = lockTable(tableId);
        User owner = table.getClaimedBy();
        if (owner == null) {
            return table;
        }
        if (!owner.getId().equals(waiterId)) {
            throw new ConflictException("Table " + table.getNumber() + " is claimed by "
                    + TableMapper.displayName(owner) + ", not you");
        }
        requireNoOpenOrder(table, "releasing");
        return clearClaim(table);
    }

    @Override
    @Transactional
    public RestaurantTable forceRelease(Long tableId) {
        return clearClaim(lockTable(tableId));
    }

    // Guests are still seated: the bill must be settled first (UC-6)
    private void requireNoOpenOrder(RestaurantTable table, String action) {
        if (orderRepository.existsByTableIdAndStatus(table.getId(), DineInOrderStatus.OPEN)) {
            throw new ConflictException("Table " + table.getNumber() + " has an open order. Settle the bill before "
                    + action + " it.");
        }
    }

    private RestaurantTable clearClaim(RestaurantTable table) {
        table.setClaimedBy(null);
        table.setClaimedAt(null);
        return tableRepository.saveAndFlush(table);
    }

    private RestaurantTable lockTable(Long id) {
        return tableRepository.findByIdForUpdate(id)
                .filter(table -> !table.getArchived())
                .orElseThrow(() -> new EntityNotFoundException("Table not found"));
    }
}
