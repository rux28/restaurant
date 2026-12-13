package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.TableService;

import java.util.List;
import java.util.Map;
import java.util.Set;

// UC-4 Claim tables on the floor plan. SecurityConfig lets waiters and managers into /api/waiter/**
@RestController
@RequestMapping("/api/waiter/tables")
public class FloorPlanController {
    @Autowired
    private TableService tableService;

    @GetMapping
    public ResponseEntity<?> getFloorPlan() {
        Map<Long, Reservation> reservations = tableService.getCurrentReservations();
        Set<Long> occupied = tableService.getOccupiedTableIds();
        List<TableDto> tables = tableService.getAllTables().stream()
                .map(table -> TableMapper.mapTableToDto(table, reservations.get(table.getId()), occupied.contains(table.getId())))
                .toList();
        return ResponseEntity.ok(tables);
    }

    @PostMapping("/{id}/claim")
    public ResponseEntity<?> claim(@AuthenticationPrincipal AuthUser waiter, @PathVariable Long id) {
        return ResponseEntity.ok(toDto(tableService.claimTable(waiter.id(), id)));
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<?> release(@AuthenticationPrincipal AuthUser waiter, @PathVariable Long id) {
        return ResponseEntity.ok(toDto(tableService.releaseTable(waiter.id(), id)));
    }

    private TableDto toDto(RestaurantTable table) {
        return TableMapper.mapTableToDto(table, tableService.getCurrentReservations().get(table.getId()),
                tableService.getOccupiedTableIds().contains(table.getId()));
    }
}
