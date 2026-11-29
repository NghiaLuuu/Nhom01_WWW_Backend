package vn.edu.iuh.nhom01_www.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReportResponse(Filters filters, Summary summary, Comparison comparison,
                             List<TrendPoint> trend, List<RouteSummary> routes,
                             CancellationSummary cancellations, TransactionPage transactions,
                             Options options, LocalDateTime generatedAt) {
    public record Filters(LocalDate from, LocalDate to, Long routeId, String status,
                          String paymentMethod, String groupBy, String dateBasis, String timezone) {}
    public record Summary(BigDecimal recordedCollections, BigDecimal demoCollections,
                          BigDecimal cancellationFees, BigDecimal simulatedRefunds,
                          long totalBookings, long paidBookings, long pendingBookings, long cancelledBookings,
                          long issuedTickets, long customers, long trips) {}
    public record Comparison(LocalDate from, LocalDate to, BigDecimal recordedCollections, BigDecimal changePercent) {}
    public record TrendPoint(LocalDate period, BigDecimal recordedCollections, BigDecimal demoCollections, long bookings) {}
    public record RouteSummary(Long routeId, String routeName, BigDecimal recordedCollections,
                               BigDecimal demoCollections, long bookings, long issuedTickets) {}
    public record ReasonCount(String reason, long count) {}
    public record CancellationSummary(long total, long pending, long approved, long rejected,
                                      long automated, BigDecimal averageProcessingMinutes, List<ReasonCount> reasons) {}
    public record BookingRow(Long id, String bookingCode, LocalDateTime createdAt, LocalDate period,
                             String customerName, String customerPhone, Long routeId, String routeName,
                             LocalDateTime departureTime, String status, List<String> paymentMethods,
                             BigDecimal totalPrice, BigDecimal recordedCollections, BigDecimal demoCollections,
                             long issuedTickets, BigDecimal cancellationFees, BigDecimal simulatedRefunds) {}
    public record CancellationRow(Long id, Long bookingId, String status, String reason, String rejectReason,
                                  String staffName, LocalDateTime createdAt, LocalDateTime resolvedAt,
                                  BigDecimal processingMinutes) {}
    public record TransactionPage(List<BookingRow> items, long totalItems, int page, int size, int totalPages) {}
    public record RouteOption(Long id, String name) {}
    public record Options(List<RouteOption> routes, List<String> paymentMethods) {}
    public record Export(ReportResponse report, List<CancellationRow> cancellationRequests) {}
}
