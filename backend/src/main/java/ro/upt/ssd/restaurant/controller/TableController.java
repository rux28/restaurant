package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.dto.TableRequest;
import ro.upt.ssd.restaurant.entity.RestaurantTable;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.service.TableService;

import java.util.List;

// Table management. Only managers get here: SecurityConfig restricts /api/manager/** to ROLE_MANAGER
@RestController
@RequestMapping("/api/manager/tables")
public class TableController {
    @Autowired
    private TableService tableService;

    @GetMapping
    public ResponseEntity<?> getAllTables() {
        List<TableDto> tables = tableService.getAllTables().stream().map(TableMapper.mapTableToDto).toList();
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
        return ResponseEntity.ok(TableMapper.mapTableToDto.apply(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTable(@PathVariable Long id) {
        tableService.deleteTable(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<?> forceRelease(@PathVariable Long id) {
        return ResponseEntity.ok(TableMapper.mapTableToDto.apply(tableService.forceRelease(id)));
    }
}
