package vn.edu.iuh.nhom01_www.trip.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.route.repository.RouteRepository;
import vn.edu.iuh.nhom01_www.trip.dto.TripRequest;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;
import vn.edu.iuh.nhom01_www.trip.service.TripBookingAvailabilityService;
import vn.edu.iuh.nhom01_www.trip.service.TripService;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TripServiceImpl implements TripService {

    private final TripRepository tripRepository;
    private final BookingRepository bookingRepository;
    private final RouteRepository routeRepository;
    private final VehicleRepository vehicleRepository;
    private final TripBookingAvailabilityService tripBookingAvailabilityService;

    @Override
    @Transactional
    public void deleteTrip(Long id) {
        Trip trip = tripRepository.findById(id)
                .orElseThrow(() -> new CustomException("Trip not found", HttpStatus.NOT_FOUND));

        List<Booking> bookings = bookingRepository.findByTripId(id);
        if (bookings != null && !bookings.isEmpty()) {
            throw new CustomException("Cannot delete trip with existing bookings", HttpStatus.CONFLICT);
        }

        tripRepository.delete(trip);
    }

    @Override
    public List<Trip> getAllTrips() {
        return getAllTrips(200);
    }

    @Override
    public List<Trip> getAllTrips(Integer limit) {
        int max = (limit != null && limit > 0) ? Math.min(limit, 500) : 200;
        Pageable pageable = PageRequest.of(0, max);
        LocalDateTime since = LocalDateTime.now().minusHours(24);
        List<Trip> trips = tripRepository.findAllUpcomingWithDetails(since, pageable);
        if (trips.isEmpty()) {
            trips = tripRepository.findAllRecentWithDetails(pageable);
        }
        tripBookingAvailabilityService.populateAvailabilityBatch(trips);
        return trips;
    }

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Override
    public List<Trip> searchTrips(String departureLocation, String arrivalLocation, String date) {
        String dep = (departureLocation != null && !departureLocation.trim().isEmpty()) ? departureLocation.trim() : null;
        String arr = (arrivalLocation != null && !arrivalLocation.trim().isEmpty()) ? arrivalLocation.trim() : null;
        Pageable pageable = PageRequest.of(0, 100);
        LocalDate todayVn = LocalDate.now(VN_ZONE);
        LocalDateTime nowMinus15 = LocalDateTime.now(VN_ZONE).minusMinutes(15);

        LocalDate parsedDate = null;
        if (date != null && !date.trim().isEmpty()) {
            try {
                parsedDate = LocalDate.parse(date.trim());
            } catch (Exception ignored) {}
        }

        // Never return future trips when user explicitly queries a past date
        if (parsedDate != null && parsedDate.isBefore(todayVn)) {
            return List.of();
        }

        // Case 1: Both departure and arrival provided
        if (dep != null && arr != null) {
            if (parsedDate != null) {
                LocalDateTime start = parsedDate.equals(todayVn) ? nowMinus15 : parsedDate.atStartOfDay();
                LocalDateTime end = parsedDate.atTime(LocalTime.MAX);
                List<Trip> trips = tripRepository.searchByRouteAndDate(dep, arr, start, end, pageable);
                tripBookingAvailabilityService.populateAvailabilityBatch(trips);
                return trips;
            }
            List<Trip> trips = tripRepository.searchByRoute(dep, arr, nowMinus15, pageable);
            tripBookingAvailabilityService.populateAvailabilityBatch(trips);
            return trips;
        }

        // Case 2: Only departure provided
        if (dep != null) {
            List<Trip> trips = filterByExactDate(tripRepository.searchByDeparture(dep, nowMinus15, pageable), parsedDate);
            tripBookingAvailabilityService.populateAvailabilityBatch(trips);
            return trips;
        }

        // Case 3: Only arrival provided
        if (arr != null) {
            List<Trip> trips = filterByExactDate(tripRepository.searchByArrival(arr, nowMinus15, pageable), parsedDate);
            tripBookingAvailabilityService.populateAvailabilityBatch(trips);
            return trips;
        }

        // Case 4: No filters provided (Search page default view: show upcoming trips)
        List<Trip> trips = filterByExactDate(tripRepository.findUpcomingTrips(nowMinus15, pageable), parsedDate);
        tripBookingAvailabilityService.populateAvailabilityBatch(trips);
        return trips;
    }

    private List<Trip> filterByExactDate(List<Trip> trips, LocalDate targetDate) {
        if (targetDate == null || trips == null || trips.isEmpty()) {
            return trips;
        }
        return trips.stream()
                .filter(t -> t.getDepartureTime() != null && targetDate.equals(t.getDepartureTime().toLocalDate()))
                .toList();
    }

    @Override
    public Trip getTripById(Long id) {
        Trip trip = tripRepository.findById(id)
                .orElseThrow(() -> new CustomException("Trip not found", HttpStatus.NOT_FOUND));
        populateAvailableSeats(trip);
        return trip;
    }

    private void populateAvailableSeats(Trip trip) {
        if (trip == null) return;
        int available = tripBookingAvailabilityService.getAvailableSeatCount(trip);
        trip.setAvailableSeats(available);
        trip.setWebBookingOpen(tripBookingAvailabilityService.isWebBookingOpen(trip));
        trip.setPosBookingOpen(tripBookingAvailabilityService.isPosBookingOpen(trip));
    }

    private static final Set<String> VALID_STATUSES = Set.of("PENDING", "RUNNING", "COMPLETED", "CANCELLED");
    private static final DateTimeFormatter CONFLICT_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    @Override
    @Transactional
    public Trip createTrip(TripRequest req) {
        Route route = routeRepository.findById(req.getRouteId())
                .orElseThrow(() -> new CustomException("Route not found", HttpStatus.NOT_FOUND));
        Vehicle vehicle = vehicleRepository.findById(req.getVehicleId())
                .orElseThrow(() -> new CustomException("Vehicle not found", HttpStatus.NOT_FOUND));

        String tripStatus = (req.getStatus() != null && !req.getStatus().isBlank())
                ? req.getStatus().trim().toUpperCase()
                : "PENDING";
        validateStatusValue(tripStatus);
        validateVehicleScheduleConflict(vehicle, route, req.getDepartureTime(), tripStatus, null);

        Trip trip = Trip.builder()
                .route(route)
                .vehicle(vehicle)
                .departureTime(req.getDepartureTime())
                .price(req.getPrice())
                .status(tripStatus)
                .build();

        Trip saved = tripRepository.save(trip);
        populateAvailableSeats(saved);
        return saved;
    }

    @Override
    @Transactional
    public Trip updateTrip(Long id, TripRequest req) {
        Trip trip = tripRepository.findById(id)
                .orElseThrow(() -> new CustomException("Trip not found", HttpStatus.NOT_FOUND));
        Route route = routeRepository.findById(req.getRouteId())
                .orElseThrow(() -> new CustomException("Route not found", HttpStatus.NOT_FOUND));
        Vehicle vehicle = vehicleRepository.findById(req.getVehicleId())
                .orElseThrow(() -> new CustomException("Vehicle not found", HttpStatus.NOT_FOUND));

        String nextStatus = trip.getStatus();
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            nextStatus = req.getStatus().trim().toUpperCase();
            validateStatusTransition(trip.getStatus(), nextStatus);
        }

        validateVehicleScheduleConflict(vehicle, route, req.getDepartureTime(), nextStatus, id);

        trip.setRoute(route);
        trip.setVehicle(vehicle);
        trip.setDepartureTime(req.getDepartureTime());
        trip.setPrice(req.getPrice());
        trip.setStatus(nextStatus);

        Trip updated = tripRepository.save(trip);
        populateAvailableSeats(updated);
        return updated;
    }

    @Override
    @Transactional
    public Trip updateTripStatus(Long id, String status) {
        Trip trip = getTripById(id);
        String nextStatus = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : "";
        validateStatusTransition(trip.getStatus(), nextStatus);
        trip.setStatus(nextStatus);
        Trip updated = tripRepository.save(trip);
        populateAvailableSeats(updated);
        return updated;
    }

    private void validateStatusValue(String status) {
        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new CustomException(
                    "Trạng thái chuyến xe không hợp lệ. Chỉ chấp nhận: PENDING, RUNNING, COMPLETED, CANCELLED.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validateStatusTransition(String currentStatus, String nextStatus) {
        validateStatusValue(nextStatus);
        if (currentStatus == null || currentStatus.isBlank() || currentStatus.equalsIgnoreCase(nextStatus)) {
            return;
        }
        String current = currentStatus.trim().toUpperCase();
        if ("COMPLETED".equals(current)) {
            throw new CustomException(
                    "Chuyến xe đã hoàn tất (COMPLETED), không thể chuyển sang trạng thái khác.",
                    HttpStatus.CONFLICT
            );
        }
        if ("CANCELLED".equals(current)) {
            throw new CustomException(
                    "Chuyến xe đã bị hủy (CANCELLED), không thể chuyển sang trạng thái khác.",
                    HttpStatus.CONFLICT
            );
        }
        if ("RUNNING".equals(current) && "PENDING".equals(nextStatus)) {
            throw new CustomException(
                    "Chuyến xe đang chạy (RUNNING), không thể chuyển ngược về Chờ khởi hành (PENDING).",
                    HttpStatus.CONFLICT
            );
        }
    }

    private static final int DEFAULT_DURATION_MINUTES = 180;

    private int resolveRouteDurationMinutes(Route route) {
        return (route != null && route.getDurationMinutes() != null && route.getDurationMinutes() > 0)
                ? route.getDurationMinutes()
                : DEFAULT_DURATION_MINUTES;
    }

    private void validateVehicleScheduleConflict(Vehicle vehicle, Route route, LocalDateTime departureTime, String status, Long excludeTripId) {
        if (vehicle == null || vehicle.getId() == null || departureTime == null) {
            return;
        }
        if ("CANCELLED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status)) {
            return;
        }

        LocalDateTime newStart = departureTime;
        LocalDateTime newEnd = departureTime.plusMinutes(resolveRouteDurationMinutes(route));

        List<Trip> activeTrips = tripRepository.findActiveTripsByVehicleId(vehicle.getId(), excludeTripId);
        if (activeTrips == null || activeTrips.isEmpty()) {
            return;
        }

        for (Trip existing : activeTrips) {
            if (existing.getDepartureTime() == null) {
                continue;
            }
            LocalDateTime existingStart = existing.getDepartureTime();
            LocalDateTime existingEnd = existingStart.plusMinutes(resolveRouteDurationMinutes(existing.getRoute()));

            boolean overlaps = !newStart.isAfter(existingEnd) && !existingStart.isAfter(newEnd);
            if (overlaps) {
                String conflictTime = existingStart.format(CONFLICT_TIME_FMT);
                String plate = vehicle.getLicensePlate() != null ? vehicle.getLicensePlate() : ("#" + vehicle.getId());
                throw new CustomException(
                        "Xe " + plate + " bị trùng lịch với chuyến #" + existing.getId()
                                + " (khởi hành lúc " + conflictTime + "). Vui lòng chọn xe khác hoặc khung giờ khác.",
                        HttpStatus.CONFLICT
                );
            }
        }
    }
}
