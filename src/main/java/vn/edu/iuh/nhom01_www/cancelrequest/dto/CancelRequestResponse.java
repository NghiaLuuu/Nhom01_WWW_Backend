package vn.edu.iuh.nhom01_www.cancelrequest.dto;

import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;
import vn.edu.iuh.nhom01_www.trip.model.Trip;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Explicit response fields: never serialize staff/customer entities (passwords, permissions, etc.). */
public record CancelRequestResponse(Long id, BookingSummary booking, String reason, String status,
                                     String rejectReason, LocalDateTime createdAt, LocalDateTime resolvedAt,
                                     StaffSummary staff) {
    public static CancelRequestResponse from(CancelRequest request) {
        Booking booking = request.getBooking();
        Trip trip = booking.getTrip();
        var customer = booking.getCustomer();
        var summary = CancelRequestSummary.from(request);
        var staff = request.getStaff();
        return new CancelRequestResponse(request.getId(),
                new BookingSummary(booking.getId(), booking.getBookingCode(), booking.getStatus(),
                        booking.getTotalPrice(), booking.getSeats(),
                        new CustomerSummary(customer.getId(), customer.getFullName(), customer.getEmail(), customer.getPhoneNumber()),
                        new TripSummary(trip.getId(), trip.getDepartureTime(), trip.getStatus(),
                                new RouteSummary(trip.getRoute().getDepartureLocation(), trip.getRoute().getArrivalLocation()),
                                trip.getVehicle() == null ? null : trip.getVehicle().getLicensePlate())),
                summary.reason(), summary.status(), summary.rejectReason(), summary.createdAt(), summary.resolvedAt(),
                staff == null ? null : new StaffSummary(staff.getId(), staff.getFullName()));
    }

    public record BookingSummary(Long id, String bookingCode, String status, BigDecimal totalPrice,
                                 List<String> seats, CustomerSummary customer, TripSummary trip) {}
    public record CustomerSummary(UUID id, String fullName, String email, String phoneNumber) {}
    public record TripSummary(Long id, LocalDateTime departureTime, String status, RouteSummary route, String licensePlate) {}
    public record RouteSummary(String departureLocation, String arrivalLocation) {}
    public record StaffSummary(UUID id, String fullName) {}
}
