package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.TableDto;
import ro.upt.ssd.restaurant.mapper.TableMapper;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.TableService;

import java.util.List;

// UC-4 Claim tables on the floor plan. SecurityConfig lets waiters and managers into /api/waiter/**
@RestController
@RequestMapping("/api/waiter/tables")
public class FloorPlanController {
    @Autowired
    private TableService tableService;

    @GetMapping
    public ResponseEntity<?> getFloorPlan() {
        List<TableDto> tables = tableService.getAllTables().stream().map(TableMapper.mapTableToDto).toList();
        return ResponseEntity.ok(tables);
    }

    @PostMapping("/{id}/claim")
    public ResponseEntity<?> claim(@AuthenticationPrincipal AuthUser waiter, @PathVariable Long id) {
        return ResponseEntity.ok(TableMapper.mapTableToDto.apply(tableService.claimTable(waiter.id(), id)));
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<?> release(@AuthenticationPrincipal AuthUser waiter, @PathVariable Long id) {
        return ResponseEntity.ok(TableMapper.mapTableToDto.apply(tableService.releaseTable(waiter.id(), id)));
    }
}
