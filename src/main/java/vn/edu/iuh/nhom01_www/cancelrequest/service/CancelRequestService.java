package vn.edu.iuh.nhom01_www.cancelrequest.service;

import vn.edu.iuh.nhom01_www.cancelrequest.dto.CancelRequestResponse;

import java.util.UUID;
import java.util.List;

public interface CancelRequestService {
    CancelRequestResponse submitCancelRequest(Long bookingId, String reason, UUID customerId);
    List<CancelRequestResponse> getRequests(String status);
    CancelRequestResponse resolveCancelRequest(Long cancelRequestId, UUID staffId, boolean isApproved, String rejectReason);
}
