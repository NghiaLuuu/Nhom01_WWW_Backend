package vn.edu.iuh.nhom01_www.cancelrequest.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.CancelRequestResponse;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancelRequestRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.service.CancelRequestService;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.ticket.model.Ticket;
import vn.edu.iuh.nhom01_www.ticket.repository.TicketRepository;
import vn.edu.iuh.nhom01_www.user.model.Staff;
import vn.edu.iuh.nhom01_www.user.repository.StaffRepository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CancelRequestServiceImpl implements CancelRequestService {
    private final CancelRequestRepository cancelRequestRepository;
    private final BookingRepository bookingRepository;
    private final StaffRepository staffRepository;
    private final TicketRepository ticketRepository;

    @Override
    @Transactional
    public CancelRequestResponse submitCancelRequest(Long bookingId, String reason, UUID customerId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .filter(b -> customerId != null && b.getCustomer().getId().equals(customerId))
                .orElseThrow(() -> new CustomException("Không tìm thấy đơn đặt vé thuộc tài khoản của bạn!", HttpStatus.NOT_FOUND));
        if (cancelRequestRepository.existsByBooking_IdAndStatus(bookingId, "PENDING")) {
            throw new CustomException("Đơn đặt vé đã có yêu cầu hủy đang chờ nhân viên xử lý!", HttpStatus.CONFLICT);
        }
        validateCancellation(booking, ticketRepository.findByBookingIdForUpdate(bookingId));
        String customerReason = reason == null || reason.isBlank() ? "Khách hàng yêu cầu hủy vé" : reason.trim();
        if (customerReason.length() > 1000) {
            throw new CustomException("Lý do hủy không được vượt quá 1000 ký tự!", HttpStatus.BAD_REQUEST);
        }
        CancelRequest request = CancelRequest.builder().booking(booking).status("PENDING").reason(customerReason).build();
        return CancelRequestResponse.from(cancelRequestRepository.save(request));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CancelRequestResponse> getRequests(String status) {
        String filter = status == null || status.isBlank() ? "PENDING" : status.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PENDING", "APPROVED", "REJECTED", "ALL").contains(filter)) {
            throw new CustomException("Trạng thái yêu cầu hủy không hợp lệ!", HttpStatus.BAD_REQUEST);
        }
        List<CancelRequest> requests = "ALL".equals(filter)
                ? cancelRequestRepository.findAllByOrderByCreatedAtDescIdDesc()
                : cancelRequestRepository.findByStatusOrderByCreatedAtDescIdDesc(filter);
        return requests.stream().map(CancelRequestResponse::from).toList();
    }

    @Override
    @Transactional
    public CancelRequestResponse resolveCancelRequest(Long requestId, UUID staffId, boolean approved, String rejectReason) {
        Long bookingId = cancelRequestRepository.findBookingIdById(requestId)
                .orElseThrow(() -> new CustomException("Không tìm thấy yêu cầu hủy vé!", HttpStatus.NOT_FOUND));
        // Always lock booking before request so submission and resolution share the same lock order.
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new CustomException("Không tìm thấy đơn đặt vé!", HttpStatus.NOT_FOUND));
        CancelRequest request = cancelRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new CustomException("Không tìm thấy yêu cầu hủy vé!", HttpStatus.NOT_FOUND));
        if (!"PENDING".equals(request.getStatus())) {
            throw new CustomException("Yêu cầu này đã được xử lý. Vui lòng làm mới danh sách!", HttpStatus.CONFLICT);
        }
        Staff staff = staffRepository.findById(staffId)
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()))
                .orElseThrow(() -> new CustomException("Tài khoản nhân viên không hợp lệ hoặc đã bị khóa!", HttpStatus.FORBIDDEN));
        if (request.getReason() == null && request.getRejectReason() != null) {
            request.setReason(request.getRejectReason());
        }
        if (approved) {
            List<Ticket> tickets = ticketRepository.findByBookingIdForUpdate(booking.getId());
            validateCancellation(booking, tickets);
            tickets.stream().filter(t -> !"RESCHEDULED".equalsIgnoreCase(t.getStatus())).forEach(Ticket::cancel);
            ticketRepository.saveAll(tickets);
            booking.cancelBooking();
            bookingRepository.save(booking);
            request.approve(staff);
        } else {
            if (rejectReason == null || rejectReason.isBlank() || rejectReason.trim().length() > 255) {
                throw new CustomException("Vui lòng nhập lý do từ chối từ 1 đến 255 ký tự!", HttpStatus.BAD_REQUEST);
            }
            request.reject(staff, rejectReason.trim());
        }
        return CancelRequestResponse.from(cancelRequestRepository.save(request));
    }

    private void validateCancellation(Booking booking, List<Ticket> tickets) {
        if (!Set.of("PAID", "PARTIALLY_CANCELLED").contains(booking.getStatus())) {
            throw new CustomException("Chỉ được yêu cầu hủy vé đã thanh toán và còn hiệu lực!", HttpStatus.CONFLICT);
        }
        if (booking.getTrip() == null || booking.getTrip().getDepartureTime() == null
                || !booking.getTrip().getDepartureTime().isAfter(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")))) {
            throw new CustomException("Chuyến xe đã khởi hành hoặc không xác định được giờ khởi hành!", HttpStatus.CONFLICT);
        }
        if (tickets.stream().anyMatch(t -> "USED".equalsIgnoreCase(t.getStatus()) || t.getUsedAt() != null)) {
            throw new CustomException("Đơn có vé đã sử dụng, không thể duyệt hủy toàn bộ đơn!", HttpStatus.CONFLICT);
        }
        if (tickets.stream().noneMatch(t -> Set.of("ISSUED", "RESERVED", "UNUSED", "NO_SHOW").contains(t.getStatus()))) {
            throw new CustomException("Đơn không còn vé hợp lệ để hủy!", HttpStatus.CONFLICT);
        }
    }
}
