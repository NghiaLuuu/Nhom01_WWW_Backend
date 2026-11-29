package vn.edu.iuh.nhom01_www.cancelrequest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.booking.service.SeatHoldRedisService;
import vn.edu.iuh.nhom01_www.booking.service.impl.BookingServiceImpl;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancelRequestRepository;
import vn.edu.iuh.nhom01_www.payment.repository.PaymentRepository;
import vn.edu.iuh.nhom01_www.seat.repository.SeatRepository;
import vn.edu.iuh.nhom01_www.ticket.repository.TicketRepository;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;
import vn.edu.iuh.nhom01_www.trip.service.TripBookingAvailabilityService;
import vn.edu.iuh.nhom01_www.user.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingCancellationSummaryTest {
    @Mock BookingRepository bookings;
    @Mock CustomerRepository customers;
    @Mock TripRepository trips;
    @Mock SeatRepository seats;
    @Mock TicketRepository tickets;
    @Mock SeatHoldRedisService holds;
    @Mock PaymentRepository payments;
    @Mock PasswordEncoder encoder;
    @Mock TripBookingAvailabilityService availability;
    @Mock CancelRequestRepository requests;
    @InjectMocks BookingServiceImpl service;

    @Test
    void customerHistoryIncludesLatestRequestWithoutChangingPaymentStatus() {
        UUID customerId = UUID.randomUUID();
        Booking booking = Booking.builder().id(10L).status("PAID").build();
        CancelRequest latest = CancelRequest.builder().id(2L).booking(booking).status("PENDING").reason("Gửi lại").build();
        CancelRequest old = CancelRequest.builder().id(1L).booking(booking).status("REJECTED").rejectReason("Lý do cũ").build();
        when(bookings.findByCustomer_IdOrderByCreatedAtDesc(customerId)).thenReturn(List.of(booking));
        when(requests.findByBooking_IdInOrderByCreatedAtDescIdDesc(List.of(10L))).thenReturn(List.of(latest, old));
        var result = service.getMyBookingHistory(customerId);
        assertEquals("PAID", result.get(0).getStatus());
        assertEquals(2L, result.get(0).getCancellationRequest().id());
        assertEquals("PENDING", result.get(0).getCancellationRequest().status());
    }

    @Test
    void bookingDetailIncludesRejectionReasonForItsOwner() {
        UUID customerId = UUID.randomUUID();
        Booking booking = Booking.builder().id(10L).status("PAID").build();
        CancelRequest request = CancelRequest.builder().id(1L).booking(booking).status("REJECTED")
                .reason("Lịch cá nhân thay đổi").rejectReason("Khách xác nhận giữ lại vé").build();
        when(bookings.findByIdAndCustomerId(10L, customerId)).thenReturn(Optional.of(booking));
        when(requests.findByBooking_IdInOrderByCreatedAtDescIdDesc(List.of(10L))).thenReturn(List.of(request));
        assertEquals("Khách xác nhận giữ lại vé", service.getBookingById(10L, customerId)
                .getCancellationRequest().rejectReason());
    }

    @Test
    void publicLookupDoesNotAttachPrivateCancellationReason() {
        Booking booking = Booking.builder().id(10L).status("PAID").build();
        when(bookings.findById(10L)).thenReturn(Optional.of(booking));
        assertNull(service.getBookingById(10L, null).getCancellationRequest());
        verifyNoInteractions(requests);
    }
}
