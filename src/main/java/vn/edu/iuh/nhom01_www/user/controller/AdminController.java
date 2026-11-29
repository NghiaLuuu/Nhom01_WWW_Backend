package vn.edu.iuh.nhom01_www.user.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.iuh.nhom01_www.common.dto.ApiResponse;
import vn.edu.iuh.nhom01_www.user.dto.StaffRequest;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.user.model.Staff;
import vn.edu.iuh.nhom01_www.user.service.UserService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    private final vn.edu.iuh.nhom01_www.booking.service.BookingService bookingService;

    @GetMapping("/staffs")
    @PreAuthorize("hasAnyAuthority('STAFF_VIEW', 'STAFF_MANAGE')")
    public ResponseEntity<ApiResponse<List<Staff>>> getAllStaffs() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", userService.getAllStaffs()));
    }

    @PostMapping("/staffs")
    @PreAuthorize("hasAnyAuthority('STAFF_CREATE', 'STAFF_MANAGE')")
    public ResponseEntity<ApiResponse<Staff>> createStaff(@RequestBody StaffRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Staff created", userService.createStaff(request)));
    }

    @PutMapping("/staffs/{id}")
    @PreAuthorize("hasAnyAuthority('STAFF_UPDATE', 'STAFF_MANAGE')")
    public ResponseEntity<ApiResponse<Staff>> updateStaff(@PathVariable UUID id, @RequestBody StaffRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Staff updated", userService.updateStaff(id, request)));
    }

    @PatchMapping("/staffs/{id}/status")
    @PreAuthorize("hasAnyAuthority('STAFF_DELETE', 'STAFF_UPDATE', 'STAFF_MANAGE')")
    public ResponseEntity<ApiResponse<Staff>> updateStaffStatus(@PathVariable UUID id, @RequestBody Map<String, String> statusBody) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Staff status updated", userService.updateStaffStatus(id, statusBody.get("status"))));
    }

    @PatchMapping("/staffs/{id}/reset-password")
    @PreAuthorize("hasAnyAuthority('STAFF_UPDATE', 'STAFF_MANAGE')")
    public ResponseEntity<ApiResponse<Staff>> resetStaffPassword(@PathVariable UUID id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Staff password reset to default (Vexe@123)", userService.resetStaffPassword(id)));
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyAuthority('CUSTOMER_VIEW', 'CUSTOMER_MANAGE')")
    public ResponseEntity<ApiResponse<List<Customer>>> getAllCustomers() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", userService.getAllCustomers()));
    }

    @PatchMapping("/customers/{id}/status")
    @PreAuthorize("hasAnyAuthority('CUSTOMER_DELETE', 'CUSTOMER_UPDATE', 'CUSTOMER_MANAGE')")
    public ResponseEntity<ApiResponse<Customer>> updateCustomerStatus(@PathVariable UUID id, @RequestBody Map<String, String> statusBody) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Customer status updated", userService.updateCustomerStatus(id, statusBody.get("status"))));
    }

    @PatchMapping("/customers/{id}/reset-password")
    @PreAuthorize("hasAnyAuthority('CUSTOMER_UPDATE', 'CUSTOMER_MANAGE')")
    public ResponseEntity<ApiResponse<Customer>> resetCustomerPassword(@PathVariable UUID id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Customer password reset to default (123456)", userService.resetCustomerPassword(id)));
    }

    @GetMapping("/statistics/revenue")
    @PreAuthorize("hasAnyAuthority('REPORT_VIEW', 'VIEW_STATISTICS')")
    public ResponseEntity<ApiResponse<Object>> getRevenueStatistics() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", userService.getRevenueStatistics()));
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasAnyAuthority('TICKET_VIEW', 'MANAGE_TICKET', 'TICKET_MANAGE')")
    public ResponseEntity<ApiResponse<List<vn.edu.iuh.nhom01_www.booking.model.Booking>>> getAllBookings() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", bookingService.getAllBookings()));
    }
}
