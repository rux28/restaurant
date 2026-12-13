package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.dto.TableRequest;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.entity.Reservation;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.service.TableService;

import java.util.List;
import java.util.Map;
import java.util.Set;

// Table management. Only managers get here: SecurityConfig restricts /api/manager/** to ROLE_MANAGER
@RestController
@RequestMapping("/api/manager/tables")
public class TableController {
    @Autowired
    private TableService tableService;

    @GetMapping
    public ResponseEntity<?> getAllTables() {
        Map<Long, Reservation> reservations = tableService.getCurrentReservations();
        Set<Long> occupied = tableService.getOccupiedTableIds();
        List<TableDto> tables = tableService.getAllTables().stream()
                .map(table -> TableMapper.mapTableToDto(table, reservations.get(table.getId()), occupied.contains(table.getId())))
                .toList();
        return ResponseEntity.ok(tables);
    }

    @PostMapping
    public ResponseEntity<?> createTable(@Validated @RequestBody TableRequest request) {
        RestaurantTable created = tableService.createTable(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TableMapper.mapTableToDto.apply(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateTable(@PathVariable Long id, @Validated @RequestBody TableRequest request) {
        RestaurantTable updated = tableService.updateTable(id, request);
        return ResponseEntity.ok(toDto(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTable(@PathVariable Long id) {
        tableService.deleteTable(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<?> forceRelease(@PathVariable Long id) {
        return ResponseEntity.ok(toDto(tableService.forceRelease(id)));
    }

    private TableDto toDto(RestaurantTable table) {
        return TableMapper.mapTableToDto(table, tableService.getCurrentReservations().get(table.getId()),
                tableService.getOccupiedTableIds().contains(table.getId()));
    }
}
