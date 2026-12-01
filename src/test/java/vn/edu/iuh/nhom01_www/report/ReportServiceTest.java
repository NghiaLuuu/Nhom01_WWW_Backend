package vn.edu.iuh.nhom01_www.report;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancellationFinancialRecord;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancelRequestRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancellationFinancialRecordRepository;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.payment.model.Payment;
import vn.edu.iuh.nhom01_www.payment.repository.PaymentRepository;
import vn.edu.iuh.nhom01_www.report.dto.ReportFilter;
import vn.edu.iuh.nhom01_www.report.service.ReportService;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.route.repository.RouteRepository;
import vn.edu.iuh.nhom01_www.ticket.model.Ticket;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.user.model.Staff;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {
    @Mock BookingRepository bookings;
    @Mock PaymentRepository payments;
    @Mock CancellationFinancialRecordRepository financials;
    @Mock CancelRequestRepository cancellations;
    @Mock RouteRepository routes;
    @InjectMocks ReportService service;
    private final List<Booking> source = new ArrayList<>();
    private final List<Payment> paymentSource = new ArrayList<>();
    private final List<CancelRequest> requestSource = new ArrayList<>();
    private final List<CancellationFinancialRecord> financialSource = new ArrayList<>();
    private Route routeA, routeB;
    private ReportFilter filter;

    @BeforeEach
    void setup() {
        routeA = Route.builder().id(1L).departureLocation("TP.HCM").arrivalLocation("Đà Lạt").build();
        routeB = Route.builder().id(2L).departureLocation("TP.HCM").arrivalLocation("Nha Trang").build();
        filter = new ReportFilter();
        filter.setFrom("2026-11-01"); filter.setTo("2026-11-30");
    }

    private Booking booking(long id, Route route, String status, String created, String ticketStatus) {
        var customer = Customer.builder().id(UUID.nameUUIDFromBytes(("customer" + id).getBytes()))
                .fullName("Khách " + id).phoneNumber("090" + id).password("SECRET_DO_NOT_EXPOSE").build();
        var trip = Trip.builder().id(route.getId()).route(route).departureTime(LocalDateTime.parse("2026-12-01T12:00:00")).build();
        var booking = Booking.builder().id(id).customer(customer).trip(trip).createdAt(LocalDateTime.parse(created))
                .status(status).totalPrice(new BigDecimal("250000")).build();
        booking.setTickets(List.of(Ticket.builder().id(id).booking(booking).ticketCode("VX" + id).status(ticketStatus).build()));
        source.add(booking);
        return booking;
    }

    private void payment(Booking booking, String method, String status, String amount) {
        paymentSource.add(Payment.builder().booking(booking).paymentMethod(method).status(status).amount(new BigDecimal(amount)).build());
    }

    private void database() {
        when(bookings.findForReport(any(), any())).thenReturn(source);
        when(routes.findAll()).thenReturn(List.of(routeA, routeB));
        if (!source.isEmpty()) {
            when(payments.findByBooking_IdIn(anyList())).thenAnswer(invocation -> {
                List<Long> ids = invocation.getArgument(0);
                return paymentSource.stream().filter(p -> ids.contains(p.getBooking().getId())).toList();
            });
            when(financials.findByBooking_IdIn(anyList())).thenAnswer(invocation -> {
                List<Long> ids = invocation.getArgument(0);
                return financialSource.stream().filter(p -> ids.contains(p.getBooking().getId())).toList();
            });
            when(cancellations.findByBooking_IdInOrderByCreatedAtDescIdDesc(anyList())).thenAnswer(invocation -> {
                List<Long> ids = invocation.getArgument(0);
                return requestSource.stream().filter(p -> ids.contains(p.getBooking().getId())).toList();
            });
        }
    }

    private void sample() {
        var paid = booking(1, routeA, "PAID", "2026-11-10T10:00:00", "ISSUED");
        payment(paid, "CASH", "SUCCESS", "500000");
        var demo = booking(2, routeB, "PAID", "2026-11-11T10:00:00", "ISSUED");
        payment(demo, "DEMO_SIMULATION", "SIMULATED_PAID", "250000");
        var cancelled = booking(3, routeA, "CANCELLED", "2026-11-12T10:00:00", "CANCELLED");
        payment(cancelled, "VNPAY", "REFUNDED", "300000");
        financialSource.add(CancellationFinancialRecord.builder().booking(cancelled).feeAmount(new BigDecimal("60000")).refundAmount(new BigDecimal("240000")).build());
        booking(4, routeA, "PENDING_PAYMENT", "2026-11-13T10:00:00", "PENDING");
        var previous = booking(5, routeA, "PAID", "2026-10-15T10:00:00", "ISSUED");
        payment(previous, "CASH", "SUCCESS", "400000");
        var staff = Staff.builder().fullName("Nhân viên").password("STAFF_SECRET").build();
        requestSource.add(CancelRequest.builder().id(10L).booking(paid).status("PENDING").reason("Thay đổi lịch trình").build());
        requestSource.add(CancelRequest.builder().id(11L).booking(paid).status("REJECTED").reason("Thay đổi lịch trình")
                .staff(staff).createdAt(LocalDateTime.parse("2026-11-10T10:00:00")).resolvedAt(LocalDateTime.parse("2026-11-10T11:00:00")).build());
        requestSource.add(CancelRequest.builder().id(12L).booking(cancelled).status("APPROVED").staff(staff).reason("Việc gia đình")
                .createdAt(LocalDateTime.parse("2026-11-12T10:00:00")).resolvedAt(LocalDateTime.parse("2026-11-12T10:30:00")).build());
        requestSource.add(CancelRequest.builder().id(13L).booking(demo).status("APPROVED").reason("Việc gia đình").build());
        database();
    }

    @Test void separatesDemoAndSimulatedRefundsWithoutSubtractingAnUnpaidRefund() {
        sample();
        var report = service.overview(filter, 0, 10);
        assertEquals(0, report.summary().recordedCollections().compareTo(new BigDecimal("800000")));
        assertEquals(0, report.summary().demoCollections().compareTo(new BigDecimal("250000")));
        assertEquals(0, report.summary().simulatedRefunds().compareTo(new BigDecimal("240000")));
        assertEquals(4, report.summary().totalBookings());
        assertEquals(2, report.summary().issuedTickets());
        assertEquals(30, report.trend().size());
        assertEquals(0, report.trend().stream().map(p -> p.recordedCollections()).reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(report.summary().recordedCollections()));
        assertEquals(0, report.comparison().changePercent().compareTo(new BigDecimal("100")));
        verify(bookings).findForReport(LocalDateTime.parse("2026-10-02T00:00:00"), LocalDateTime.parse("2026-12-01T00:00:00"));
    }

    @Test void appliesRouteStatusAndPaymentFiltersToKpisChartsRowsAndComparison() {
        sample();
        filter.setRouteId(1L); filter.setStatus("PAID"); filter.setPaymentMethod("CASH");
        var report = service.overview(filter, 0, 10);
        assertEquals(1, report.summary().totalBookings());
        assertEquals(1, report.routes().size());
        assertEquals(1, report.transactions().totalItems());
        assertEquals(0, report.summary().recordedCollections().compareTo(new BigDecimal("500000")));
        assertEquals(0, report.comparison().changePercent().compareTo(new BigDecimal("25")));
        assertEquals(2, report.cancellations().total());
    }

    @Test void failedPaymentAndPendingPaymentDoNotInventCollectionsFromBookingPrice() {
        var booking = booking(1, routeA, "PAID", "2026-11-10T10:00:00", "ISSUED");
        payment(booking, "VNPAY", "FAILED", "250000");
        database();
        assertEquals(0, service.overview(filter, 0, 10).summary().recordedCollections().signum());
    }

    @Test void pendingCancellationUsesRequestStatusRatherThanChangingPaidBooking() {
        sample(); filter.setStatus("CANCEL_REQUESTED");
        var report = service.overview(filter, 0, 10);
        assertEquals(1, report.transactions().totalItems());
        assertEquals("PAID", report.transactions().items().get(0).status());
        assertEquals(1, report.cancellations().pending());
    }

    @Test void processingAverageExcludesAutomatedActionsAndPendingRequests() {
        sample();
        var summary = service.overview(filter, 0, 10).cancellations();
        assertEquals(4, summary.total());
        assertEquals(1, summary.automated());
        assertEquals(0, summary.averageProcessingMinutes().compareTo(new BigDecimal("45")));
        assertEquals(2, summary.reasons().get(0).count());
    }

    @Test void aggregatesAllRowsNotOnlyTheOldTwoHundredBookingLimit() {
        LongStream.rangeClosed(1, 250).forEach(id -> {
            var booking = booking(id, routeA, "PAID", "2026-11-10T10:00:00", "ISSUED");
            payment(booking, "CASH", "SUCCESS", "100000");
        });
        database();
        var report = service.overview(filter, 1, 10);
        assertEquals(250, report.summary().totalBookings());
        assertEquals(250, report.transactions().totalItems());
        assertEquals(25, report.transactions().totalPages());
        assertEquals(10, report.transactions().items().size());
        assertEquals(0, report.summary().recordedCollections().compareTo(new BigDecimal("25000000")));
        assertEquals(250, service.export(filter).report().transactions().items().size());
    }

    @Test void rejectsOversizedExportsInsteadOfSilentlyTruncating() {
        LongStream.rangeClosed(1, 5001).forEach(id -> booking(id, routeA, "PAID", "2026-11-10T10:00:00", "ISSUED"));
        database();
        var error = assertThrows(CustomException.class, () -> service.export(filter));
        assertTrue(error.getMessage().contains("5000"));
    }

    @Test void fillsEmptyPeriodsAndHandlesZeroPreviousCollections() {
        database();
        var report = service.overview(filter, 0, 10);
        assertEquals(30, report.trend().size());
        assertEquals(0, report.summary().totalBookings());
        assertNull(report.comparison().changePercent());
        assertNull(report.cancellations().averageProcessingMinutes());
        assertEquals(1, report.transactions().totalPages());
        assertTrue(report.transactions().items().isEmpty());
    }

    @Test void groupsWeeksFromMondayAndMonthsFromFirstDay() {
        sample(); filter.setGroupBy("WEEK");
        assertEquals("2026-10-26", service.overview(filter, 0, 10).trend().get(0).period().toString());
        filter.setGroupBy("MONTH");
        var report = service.overview(filter, 0, 10);
        assertEquals(1, report.trend().size());
        assertEquals("2026-11-01", report.trend().get(0).period().toString());
    }

    @Test void validatesDateWindowAndQueryValuesBeforeReadingDatabase() {
        filter.setFrom("2026-12-01");
        assertThrows(CustomException.class, () -> service.overview(filter, 0, 10));
        filter.setFrom("not-a-date");
        assertThrows(CustomException.class, () -> service.overview(filter, 0, 10));
        filter.setFrom("2020-01-01");
        assertThrows(CustomException.class, () -> service.overview(filter, 0, 10));
        filter.setFrom("2026-11-01"); filter.setStatus("BAD");
        assertThrows(CustomException.class, () -> service.overview(filter, 0, 10));
        filter.setStatus("ALL"); filter.setGroupBy("BAD");
        assertThrows(CustomException.class, () -> service.overview(filter, 0, 10));
        assertThrows(CustomException.class, () -> service.overview(filter, -1, 10));
        assertThrows(CustomException.class, () -> service.overview(filter, 0, 101));
        verifyNoInteractions(bookings);
    }

    @Test void serializedReportsDoNotExposeUserOrStaffSecrets() throws Exception {
        sample();
        var json = new ObjectMapper().registerModule(new JavaTimeModule()).writeValueAsString(service.export(filter));
        assertFalse(json.contains("password"));
        assertFalse(json.contains("SECRET"));
        assertTrue(json.contains("customerName"));
    }
}
