package ro.upt.ssd.restaurant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ro.upt.ssd.restaurant.dto.CreateStaffRequest;
import ro.upt.ssd.restaurant.dto.StaffDto;
import ro.upt.ssd.restaurant.dto.UpdateRoleRequest;
import ro.upt.ssd.restaurant.dto.UpdateStatusRequest;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.mapper.StaffMapper;
import ro.upt.ssd.restaurant.security.AuthUser;
import ro.upt.ssd.restaurant.service.StaffService;

import java.util.List;

// Only managers get here: SecurityConfig restricts /api/manager/** to ROLE_MANAGER
@RestController
@RequestMapping("/api/manager/staff")
public class StaffController {
    @Autowired
    private StaffService staffService;

    @GetMapping
    public ResponseEntity<?> getAllStaff() {
        List<StaffDto> staff = staffService.getAllStaff().stream()
                .map(StaffMapper.mapUserToStaffDto)
                .toList();
        return ResponseEntity.ok(staff);
    }

    @PostMapping
    public ResponseEntity<?> createStaff(@Validated @RequestBody CreateStaffRequest request) {
        User created = staffService.createStaff(request.getEmail(), request.getName(), request.getRole());
        return ResponseEntity.status(HttpStatus.CREATED).body(StaffMapper.mapUserToStaffDto.apply(created));
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<?> changeRole(@AuthenticationPrincipal AuthUser manager,
                                        @PathVariable Long id,
                                        @Validated @RequestBody UpdateRoleRequest request) {
        User updated = staffService.changeRole(manager.id(), id, request.getRole());
        return ResponseEntity.ok(StaffMapper.mapUserToStaffDto.apply(updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> changeStatus(@AuthenticationPrincipal AuthUser manager,
                                          @PathVariable Long id,
                                          @Validated @RequestBody UpdateStatusRequest request) {
        User updated = staffService.changeStatus(manager.id(), id, request.getStatus());
        return ResponseEntity.ok(StaffMapper.mapUserToStaffDto.apply(updated));
    }
}
