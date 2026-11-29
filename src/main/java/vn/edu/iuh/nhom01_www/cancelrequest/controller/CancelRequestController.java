package vn.edu.iuh.nhom01_www.cancelrequest.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.CancelRequestDto;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.CancelRequestResponse;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.ResolveCancelRequestDto;
import vn.edu.iuh.nhom01_www.cancelrequest.service.CancelRequestService;
import vn.edu.iuh.nhom01_www.common.dto.ApiResponse;
import vn.edu.iuh.nhom01_www.common.security.service.CurrentUserService;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/cancel-requests")
@RequiredArgsConstructor
public class CancelRequestController {

    private final CancelRequestService cancelRequestService;
    private final CurrentUserService currentUserService;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<CancelRequestResponse>> submitCancelRequest(@Valid @RequestBody CancelRequestDto request) {
        var created = cancelRequestService.submitCancelRequest(request.getBookingId(), request.getReason(),
                currentUserService.getCurrentCustomer().getId());
        return ResponseEntity.ok(ApiResponse.success(created, "Đã gửi yêu cầu hủy vé. Vui lòng chờ nhân viên xử lý."));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<List<CancelRequestResponse>>> getPendingRequests(
            @RequestParam(defaultValue = "PENDING") String status) {
        return ResponseEntity.ok(ApiResponse.success(cancelRequestService.getRequests(status)));
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<CancelRequestResponse>> resolveCancelRequest(
            @PathVariable Long id, @Valid @RequestBody ResolveCancelRequestDto body) {
        var request = cancelRequestService.resolveCancelRequest(id, currentUserService.getCurrentStaff().getId(),
                body.getIsApproved(), body.getRejectReason());
        return ResponseEntity.ok(ApiResponse.success(request,
                body.getIsApproved() ? "Đã duyệt hủy vé. Hoàn tiền được xử lý riêng theo chính sách." : "Đã từ chối yêu cầu hủy vé."));
    }
}
