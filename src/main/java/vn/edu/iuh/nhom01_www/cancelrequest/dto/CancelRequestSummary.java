package vn.edu.iuh.nhom01_www.cancelrequest.dto;

import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;

import java.time.LocalDateTime;

public record CancelRequestSummary(Long id, String status, String reason, String rejectReason,
                                   LocalDateTime createdAt, LocalDateTime resolvedAt) {
    public static CancelRequestSummary from(CancelRequest request) {
        String reason = request.getReason();
        // Older pending requests stored the customer's reason in rejectReason.
        if ((reason == null || reason.isBlank()) && !"REJECTED".equals(request.getStatus())) {
            reason = request.getRejectReason();
        }
        return new CancelRequestSummary(request.getId(), request.getStatus(), reason,
                "REJECTED".equals(request.getStatus()) ? request.getRejectReason() : null,
                request.getCreatedAt(), request.getResolvedAt());
    }
}
