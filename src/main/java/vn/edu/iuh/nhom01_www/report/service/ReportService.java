package vn.edu.iuh.nhom01_www.report.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.CancelRequestSummary;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancellationFinancialRecord;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancelRequestRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancellationFinancialRecordRepository;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.payment.model.Payment;
import vn.edu.iuh.nhom01_www.payment.repository.PaymentRepository;
import vn.edu.iuh.nhom01_www.report.dto.ReportFilter;
import vn.edu.iuh.nhom01_www.report.dto.ReportResponse;
import vn.edu.iuh.nhom01_www.report.dto.ReportResponse.*;
import vn.edu.iuh.nhom01_www.route.repository.RouteRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** A booking-created cohort report, not a bank reconciliation or a profit/loss statement. */
@Service
@RequiredArgsConstructor
public class ReportService {
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final CancellationFinancialRecordRepository financialRepository;
    private final CancelRequestRepository cancelRequestRepository;
    private final RouteRepository routeRepository;
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int EXPORT_LIMIT = 5000;
    private static final Set<String> PAID = Set.of("PAID", "PARTIALLY_CANCELLED", "COMPLETED");
    private static final Set<String> ISSUED = Set.of("ISSUED", "USED", "UNUSED", "RESERVED", "NO_SHOW");

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReportResponse overview(ReportFilter filter, int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 100) throw invalid("Phân trang không hợp lệ!");
        return build(filter, page, size).report();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReportResponse.Export export(ReportFilter filter) {
        var result = build(filter, 0, EXPORT_LIMIT);
        if (result.report().transactions().totalItems() > EXPORT_LIMIT) {
            throw invalid("Mỗi lần xuất tối đa 5000 đơn. Vui lòng thu hẹp khoảng ngày hoặc tuyến xe!");
        }
        return result;
    }

    private ReportResponse.Export build(ReportFilter raw, int page, int size) {
        Filters filter = normalize(raw);
        long days = ChronoUnit.DAYS.between(filter.from(), filter.to()) + 1;
        LocalDate previousFrom = filter.from().minusDays(days);
        List<Booking> bookings = bookingRepository.findForReport(previousFrom.atStartOfDay(), filter.to().plusDays(1).atStartOfDay());
        Map<Long, List<Payment>> payments = new HashMap<>();
        Map<Long, List<CancellationFinancialRecord>> financials = new HashMap<>();
        Map<Long, List<CancelRequest>> requests = new HashMap<>();
        // Bounded IN queries, not one database round trip for every booking.
        List<Long> ids = bookings.stream().map(Booking::getId).toList();
        for (int offset = 0; offset < ids.size(); offset += 500) {
            List<Long> batch = ids.subList(offset, Math.min(offset + 500, ids.size()));
            paymentRepository.findByBooking_IdIn(batch).forEach(p -> payments.computeIfAbsent(p.getBooking().getId(), k -> new ArrayList<>()).add(p));
            financialRepository.findByBooking_IdIn(batch).forEach(r -> financials.computeIfAbsent(r.getBooking().getId(), k -> new ArrayList<>()).add(r));
            cancelRequestRepository.findByBooking_IdInOrderByCreatedAtDescIdDesc(batch)
                    .forEach(r -> requests.computeIfAbsent(r.getBooking().getId(), k -> new ArrayList<>()).add(r));
        }
        List<Booking> matching = bookings.stream().filter(b -> matches(b, filter, payments, requests)).toList();
        List<Booking> current = matching.stream().filter(b -> !b.getCreatedAt().toLocalDate().isBefore(filter.from())).toList();
        List<BookingRow> rows = current.stream().map(b -> row(b, filter, payments, financials)).toList();
        BigDecimal previousCollections = matching.stream().filter(b -> b.getCreatedAt().toLocalDate().isBefore(filter.from()))
                .map(b -> collections(payments.getOrDefault(b.getId(), List.of()), false))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal collected = sum(rows, BookingRow::recordedCollections);
        BigDecimal percent = previousCollections.signum() == 0 ? null : collected.subtract(previousCollections)
                .multiply(BigDecimal.valueOf(100)).divide(previousCollections, 2, RoundingMode.HALF_UP);
        Summary summary = new Summary(collected, sum(rows, BookingRow::demoCollections), sum(rows, BookingRow::cancellationFees),
                sum(rows, BookingRow::simulatedRefunds), rows.size(), rows.stream().filter(r -> PAID.contains(r.status())).count(),
                rows.stream().filter(r -> "PENDING_PAYMENT".equals(r.status())).count(),
                rows.stream().filter(r -> "CANCELLED".equals(r.status())).count(),
                rows.stream().mapToLong(BookingRow::issuedTickets).sum(),
                current.stream().map(b -> b.getCustomer().getId()).distinct().count(),
                current.stream().map(b -> b.getTrip().getId()).distinct().count());
        List<CancellationRow> cancellationRows = current.stream().flatMap(b -> requests.getOrDefault(b.getId(), List.of()).stream())
                .map(this::cancellationRow).toList();
        List<RouteSummary> routeSummaries = rows.stream().collect(Collectors.groupingBy(BookingRow::routeId)).values().stream()
                .map(group -> new RouteSummary(group.get(0).routeId(), group.get(0).routeName(), sum(group, BookingRow::recordedCollections),
                        sum(group, BookingRow::demoCollections), group.size(), group.stream().mapToLong(BookingRow::issuedTickets).sum()))
                .sorted(Comparator.comparing(RouteSummary::recordedCollections).reversed().thenComparing(RouteSummary::routeName)).toList();
        List<TrendPoint> trend = new ArrayList<>();
        Map<LocalDate, List<BookingRow>> byPeriod = rows.stream().collect(Collectors.groupingBy(BookingRow::period));
        for (LocalDate period = bucket(filter.from(), filter.groupBy()); !period.isAfter(filter.to()); period = next(period, filter.groupBy())) {
            List<BookingRow> group = byPeriod.getOrDefault(period, List.of());
            trend.add(new TrendPoint(period, sum(group, BookingRow::recordedCollections), sum(group, BookingRow::demoCollections), group.size()));
        }
        int totalPages = Math.max(1, (int) Math.ceil((double) rows.size() / size));
        int actualPage = Math.min(page, totalPages - 1);
        int start = Math.min(actualPage * size, rows.size());
        var routeOptions = routeRepository.findAll().stream().map(r -> new RouteOption(r.getId(), r.getDepartureLocation() + " → " + r.getArrivalLocation()))
                .sorted(Comparator.comparing(RouteOption::name)).toList();
        Set<String> methods = new TreeSet<>(List.of("CASH", "VNPAY", "DEMO_SIMULATION"));
        payments.values().stream().flatMap(Collection::stream).map(Payment::getPaymentMethod).filter(Objects::nonNull).forEach(methods::add);
        var response = new ReportResponse(filter, summary,
                new Comparison(previousFrom, filter.from().minusDays(1), previousCollections, percent),
                trend, routeSummaries, cancellationSummary(cancellationRows),
                new TransactionPage(rows.subList(start, Math.min(start + size, rows.size())), rows.size(), actualPage, size, totalPages),
                new Options(routeOptions, List.copyOf(methods)), LocalDateTime.now(ZONE));
        return new ReportResponse.Export(response, cancellationRows);
    }

    private boolean matches(Booking booking, Filters filter, Map<Long, List<Payment>> payments, Map<Long, List<CancelRequest>> requests) {
        if (filter.routeId() != null && !filter.routeId().equals(booking.getTrip().getRoute().getId())) return false;
        if (!"ALL".equals(filter.status())) {
            boolean statusMatches = "CANCEL_REQUESTED".equals(filter.status())
                    ? requests.getOrDefault(booking.getId(), List.of()).stream().anyMatch(r -> "PENDING".equals(r.getStatus()))
                    : filter.status().equals(booking.getStatus());
            if (!statusMatches) return false;
        }
        return "ALL".equals(filter.paymentMethod()) || payments.getOrDefault(booking.getId(), List.of()).stream()
                .anyMatch(p -> filter.paymentMethod().equalsIgnoreCase(p.getPaymentMethod()));
    }

    private BookingRow row(Booking b, Filters filter, Map<Long, List<Payment>> payments, Map<Long, List<CancellationFinancialRecord>> financials) {
        List<Payment> records = payments.getOrDefault(b.getId(), List.of());
        List<CancellationFinancialRecord> cancellations = financials.getOrDefault(b.getId(), List.of());
        return new BookingRow(b.getId(), b.getBookingCode(), b.getCreatedAt(), bucket(b.getCreatedAt().toLocalDate(), filter.groupBy()),
                b.getCustomer().getFullName(), b.getCustomer().getPhoneNumber(), b.getTrip().getRoute().getId(),
                b.getTrip().getRoute().getDepartureLocation() + " → " + b.getTrip().getRoute().getArrivalLocation(),
                b.getTrip().getDepartureTime(), b.getStatus(), records.stream().map(Payment::getPaymentMethod).filter(Objects::nonNull).distinct().sorted().toList(),
                value(b.getTotalPrice()), collections(records, false), collections(records, true),
                b.getTickets() == null ? 0 : b.getTickets().stream().filter(t -> ISSUED.contains(t.getStatus())).count(),
                cancellations.stream().map(r -> value(r.getFeeAmount())).reduce(BigDecimal.ZERO, BigDecimal::add),
                cancellations.stream().map(r -> value(r.getRefundAmount())).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal collections(List<Payment> payments, boolean demo) {
        return payments.stream().filter(p -> {
            boolean isDemo = "DEMO_SIMULATION".equalsIgnoreCase(p.getPaymentMethod()) || "SIMULATED_PAID".equals(p.getStatus());
            return isDemo == demo && Set.of("SUCCESS", "SIMULATED_PAID", "REFUNDED").contains(p.getStatus());
        }).map(p -> value(p.getAmount())).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CancellationRow cancellationRow(CancelRequest request) {
        var summary = CancelRequestSummary.from(request);
        BigDecimal minutes = request.getCreatedAt() != null && request.getResolvedAt() != null
                ? BigDecimal.valueOf(Math.max(0, Duration.between(request.getCreatedAt(), request.getResolvedAt()).getSeconds()))
                    .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP) : null;
        return new CancellationRow(request.getId(), request.getBooking().getId(), request.getStatus(), summary.reason(), summary.rejectReason(),
                request.getStaff() == null ? null : request.getStaff().getFullName(), request.getCreatedAt(), request.getResolvedAt(), minutes);
    }

    private CancellationSummary cancellationSummary(List<CancellationRow> rows) {
        List<BigDecimal> times = rows.stream().filter(r -> r.staffName() != null && !"PENDING".equals(r.status()))
                .map(CancellationRow::processingMinutes).filter(Objects::nonNull).toList();
        BigDecimal average = times.isEmpty() ? null : times.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(times.size()), 2, RoundingMode.HALF_UP);
        var reasons = rows.stream().collect(Collectors.groupingBy(r -> r.reason() == null || r.reason().isBlank()
                        ? "Không có thông tin lý do" : r.reason().trim(), Collectors.counting())).entrySet().stream()
                .map(e -> new ReasonCount(e.getKey(), e.getValue())).sorted(Comparator.comparingLong(ReasonCount::count).reversed()
                        .thenComparing(ReasonCount::reason)).limit(5).toList();
        return new CancellationSummary(rows.size(), rows.stream().filter(r -> "PENDING".equals(r.status())).count(),
                rows.stream().filter(r -> "APPROVED".equals(r.status())).count(), rows.stream().filter(r -> "REJECTED".equals(r.status())).count(),
                rows.stream().filter(r -> r.staffName() == null && "APPROVED".equals(r.status())).count(), average, reasons);
    }

    private Filters normalize(ReportFilter raw) {
        try {
            LocalDate to = raw.getTo() == null || raw.getTo().isBlank() ? LocalDate.now(ZONE) : LocalDate.parse(raw.getTo());
            LocalDate from = raw.getFrom() == null || raw.getFrom().isBlank() ? to.minusDays(29) : LocalDate.parse(raw.getFrom());
            if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= 366) throw invalid("Khoảng báo cáo phải từ 1 đến 366 ngày, ngày bắt đầu không sau ngày kết thúc!");
            String status = upper(raw.getStatus(), "ALL");
            if (!Set.of("ALL", "PAID", "PARTIALLY_CANCELLED", "COMPLETED", "PENDING_PAYMENT", "CANCELLED", "CANCEL_REQUESTED").contains(status)) throw invalid("Trạng thái đơn không hợp lệ!");
            String group = upper(raw.getGroupBy(), "DAY");
            if (!Set.of("DAY", "WEEK", "MONTH").contains(group)) throw invalid("Nhóm thời gian không hợp lệ!");
            if (raw.getRouteId() != null && raw.getRouteId() < 1) throw invalid("Tuyến xe không hợp lệ!");
            String method = upper(raw.getPaymentMethod(), "ALL");
            if (!method.matches("[A-Z0-9_ -]{1,40}")) throw invalid("Phương thức thanh toán không hợp lệ!");
            return new Filters(from, to, raw.getRouteId(), status, method, group, "BOOKING_CREATED_AT", ZONE.getId());
        } catch (java.time.format.DateTimeParseException ex) {
            throw invalid("Ngày báo cáo phải có định dạng yyyy-MM-dd!");
        }
    }

    private LocalDate bucket(LocalDate date, String group) {
        return switch (group) {
            case "WEEK" -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "MONTH" -> date.withDayOfMonth(1);
            default -> date;
        };
    }
    private LocalDate next(LocalDate date, String group) {
        return switch (group) { case "WEEK" -> date.plusWeeks(1); case "MONTH" -> date.plusMonths(1); default -> date.plusDays(1); };
    }
    private BigDecimal sum(List<BookingRow> rows, Function<BookingRow, BigDecimal> field) {
        return rows.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    private BigDecimal value(BigDecimal amount) { return amount == null ? BigDecimal.ZERO : amount; }
    private String upper(String input, String fallback) { return input == null || input.isBlank() ? fallback : input.trim().toUpperCase(Locale.ROOT); }
    private CustomException invalid(String message) { return new CustomException(message, HttpStatus.BAD_REQUEST); }
}
