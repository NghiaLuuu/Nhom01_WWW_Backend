package vn.edu.iuh.nhom01_www.cancelrequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.CancelRequestResponse;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancelRequestRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.service.impl.CancelRequestServiceImpl;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.seat.model.Seat;
import vn.edu.iuh.nhom01_www.ticket.model.Ticket;
import vn.edu.iuh.nhom01_www.ticket.repository.TicketRepository;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.user.model.Staff;
import vn.edu.iuh.nhom01_www.user.repository.StaffRepository;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CancelRequestServiceTest {
    @Mock CancelRequestRepository requests;
    @Mock BookingRepository bookings;
    @Mock StaffRepository staffs;
    @Mock TicketRepository tickets;
    @InjectMocks CancelRequestServiceImpl service;

    private Customer customer;
    private Staff staff;
    private Booking booking;
    private Ticket ticket;
    private CancelRequest request;

    @BeforeEach
    void setup() {
        customer = Customer.builder().id(UUID.randomUUID()).fullName("Nguyễn Văn An")
                .email("customer@example.com").phoneNumber("0901234567").password("DO_NOT_EXPOSE_CUSTOMER").build();
        staff = Staff.builder().id(UUID.randomUUID()).fullName("Nhân viên Một").status("ACTIVE")
                .password("DO_NOT_EXPOSE_STAFF").build();
        Trip trip = Trip.builder().id(10L).status("SCHEDULED")
                .departureTime(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(2))
                .route(Route.builder().departureLocation("TP.HCM").arrivalLocation("Đà Lạt").build())
                .vehicle(Vehicle.builder().licensePlate("51B-12345").build()).build();
        booking = Booking.builder().id(100L).status("PAID").customer(customer).trip(trip)
                .totalPrice(new BigDecimal("250000")).build();
        ticket = Ticket.builder().id(1L).booking(booking).status("ISSUED").price(booking.getTotalPrice())
                .ticketCode("VX100").seat(Seat.builder().id(1L).seatName("A01").build()).build();
        booking.setTickets(List.of(ticket));
        request = CancelRequest.builder().id(5L).booking(booking).status("PENDING").reason("Thay đổi lịch trình").build();
    }

    private void submissionContext() {
        when(bookings.findByIdForUpdate(100L)).thenReturn(Optional.of(booking));
    }

    private void resolutionContext() {
        when(requests.findBookingIdById(5L)).thenReturn(Optional.of(100L));
        when(bookings.findByIdForUpdate(100L)).thenReturn(Optional.of(booking));
        when(requests.findByIdForUpdate(5L)).thenReturn(Optional.of(request));
    }

    private void saveRequests() {
        when(requests.save(any(CancelRequest.class))).thenAnswer(invocation -> {
            CancelRequest saved = invocation.getArgument(0);
            if (saved.getId() == null) saved.setId(6L);
            return saved;
        });
    }

    @Test
    void customerSubmissionCreatesPendingRequestWithoutCancellingPaidBooking() {
        submissionContext();
        when(tickets.findByBookingIdForUpdate(100L)).thenReturn(List.of(ticket));
        saveRequests();
        var result = service.submitCancelRequest(100L, "  Thay đổi lịch trình  ", customer.getId());
        assertEquals("PENDING", result.status());
        assertEquals("Thay đổi lịch trình", result.reason());
        assertNull(result.rejectReason());
        assertEquals("PAID", booking.getStatus());
        assertEquals("ISSUED", ticket.getStatus());
        verify(tickets, never()).saveAll(any());
    }

    @Test
    void customerCannotSubmitForSomeoneElsesBooking() {
        submissionContext();
        var error = assertThrows(CustomException.class,
                () -> service.submitCancelRequest(100L, "Hủy", UUID.randomUUID()));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        verify(requests, never()).save(any());
    }

    @Test
    void duplicatePendingRequestIsRejectedBeforeAnyChange() {
        submissionContext();
        when(requests.existsByBooking_IdAndStatus(100L, "PENDING")).thenReturn(true);
        var error = assertThrows(CustomException.class,
                () -> service.submitCancelRequest(100L, "Hủy", customer.getId()));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(requests, never()).save(any());
    }

    @Test
    void usedTicketCannotBeSubmittedForCancellation() {
        submissionContext();
        ticket.use();
        when(tickets.findByBookingIdForUpdate(100L)).thenReturn(List.of(ticket));
        assertThrows(CustomException.class, () -> service.submitCancelRequest(100L, "Hủy", customer.getId()));
        verify(requests, never()).save(any());
    }

    @Test
    void departedTripCannotBeSubmittedForCancellation() {
        submissionContext();
        booking.getTrip().setDepartureTime(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusMinutes(1));
        when(tickets.findByBookingIdForUpdate(100L)).thenReturn(List.of(ticket));
        assertThrows(CustomException.class, () -> service.submitCancelRequest(100L, "Hủy", customer.getId()));
    }

    @Test
    void unpaidBookingCannotBeSubmittedForCancellation() {
        submissionContext();
        booking.setStatus("PENDING_PAYMENT");
        when(tickets.findByBookingIdForUpdate(100L)).thenReturn(List.of(ticket));
        assertThrows(CustomException.class, () -> service.submitCancelRequest(100L, "Hủy", customer.getId()));
    }

    @Test
    void approvalCancelsTicketsAndBookingAndRecordsAuthenticatedStaff() {
        resolutionContext();
        when(staffs.findById(staff.getId())).thenReturn(Optional.of(staff));
        when(tickets.findByBookingIdForUpdate(100L)).thenReturn(List.of(ticket));
        saveRequests();
        var result = service.resolveCancelRequest(5L, staff.getId(), true, "");
        assertEquals("APPROVED", result.status());
        assertEquals("CANCELLED", ticket.getStatus());
        assertEquals("CANCELLED", booking.getStatus());
        assertSame(staff, request.getStaff());
        assertNotNull(result.resolvedAt());
        assertEquals(staff.getId(), result.staff().id());
        verify(tickets).saveAll(List.of(ticket));
        verify(bookings).save(booking);
    }

    @Test
    void rejectionPreservesPaidBookingAndStoresSeparateReasons() {
        resolutionContext();
        when(staffs.findById(staff.getId())).thenReturn(Optional.of(staff));
        saveRequests();
        var result = service.resolveCancelRequest(5L, staff.getId(), false, "  Khách đã xác nhận giữ vé  ");
        assertEquals("REJECTED", result.status());
        assertEquals("Khách đã xác nhận giữ vé", result.rejectReason());
        assertEquals("Thay đổi lịch trình", result.reason());
        assertEquals("PAID", booking.getStatus());
        assertEquals("ISSUED", ticket.getStatus());
        verify(bookings, never()).save(any());
    }

    @Test
    void rejectionRequiresNonBlankReason() {
        resolutionContext();
        when(staffs.findById(staff.getId())).thenReturn(Optional.of(staff));
        assertThrows(CustomException.class, () -> service.resolveCancelRequest(5L, staff.getId(), false, "  "));
        assertEquals("PENDING", request.getStatus());
        verify(requests, never()).save(any());
    }

    @Test
    void processedRequestCannotBeResolvedTwice() {
        resolutionContext();
        request.setStatus("APPROVED");
        var error = assertThrows(CustomException.class, () -> service.resolveCancelRequest(5L, staff.getId(), true, ""));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(requests, never()).save(any());
    }

    @Test
    void approvalRechecksTicketUsedSinceSubmission() {
        resolutionContext();
        when(staffs.findById(staff.getId())).thenReturn(Optional.of(staff));
        ticket.use();
        when(tickets.findByBookingIdForUpdate(100L)).thenReturn(List.of(ticket));
        assertThrows(CustomException.class, () -> service.resolveCancelRequest(5L, staff.getId(), true, ""));
        assertEquals("PENDING", request.getStatus());
        assertEquals("PAID", booking.getStatus());
    }

    @Test
    void staffCanLoadPendingAndHistoryInsteadOfAnEmptyPlaceholder() {
        when(requests.findByStatusOrderByCreatedAtDescIdDesc("PENDING")).thenReturn(List.of(request));
        assertEquals(1, service.getRequests(null).size());
        when(requests.findAllByOrderByCreatedAtDescIdDesc()).thenReturn(List.of(request));
        assertEquals(1, service.getRequests("ALL").size());
        assertThrows(CustomException.class, () -> service.getRequests("INVALID"));
    }

    @Test
    void legacyPendingReasonIsPreservedOnRejection() {
        resolutionContext();
        request.setReason(null);
        request.setRejectReason("Lý do khách từ dữ liệu cũ");
        when(staffs.findById(staff.getId())).thenReturn(Optional.of(staff));
        saveRequests();
        var result = service.resolveCancelRequest(5L, staff.getId(), false, "Không đủ điều kiện");
        assertEquals("Lý do khách từ dữ liệu cũ", result.reason());
        assertEquals("Không đủ điều kiện", result.rejectReason());
    }

    @Test
    void responseDoesNotExposeCustomerOrStaffPasswords() throws Exception {
        request.approve(staff);
        String json = new ObjectMapper().registerModule(new JavaTimeModule())
                .writeValueAsString(CancelRequestResponse.from(request));
        assertFalse(json.contains("password"));
        assertFalse(json.contains("DO_NOT_EXPOSE"));
        assertTrue(json.contains("VX100"));
    }
}
