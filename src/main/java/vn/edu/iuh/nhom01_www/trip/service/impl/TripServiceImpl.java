package vn.edu.iuh.nhom01_www.trip.service.impl;

import lombok.RequiredArgsConstructor;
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
import vn.edu.iuh.nhom01_www.trip.service.TripService;
import vn.edu.iuh.nhom01_www.trip.service.TripBookingAvailabilityService;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;

import java.util.List;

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
        List<Trip> trips = tripRepository.findAll();
        trips.forEach(this::populateAvailableSeats);
        return trips;
    }

    @Override
    public List<Trip> searchTrips(String departureLocation, String arrivalLocation, String date) {
        List<Trip> trips = tripRepository.findAll();
        if ((departureLocation != null && !departureLocation.isBlank()) ||
            (arrivalLocation != null && !arrivalLocation.isBlank()) ||
            (date != null && !date.isBlank())) {
            trips = trips.stream().filter(t -> {
                boolean matchDep = departureLocation == null || departureLocation.isBlank() ||
                        (t.getRoute() != null && t.getRoute().getDepartureLocation() != null &&
                         t.getRoute().getDepartureLocation().toLowerCase().contains(departureLocation.trim().toLowerCase()));
                boolean matchArr = arrivalLocation == null || arrivalLocation.isBlank() ||
                        (t.getRoute() != null && t.getRoute().getArrivalLocation() != null &&
                         t.getRoute().getArrivalLocation().toLowerCase().contains(arrivalLocation.trim().toLowerCase()));
                boolean matchDate = true;
                if (date != null && !date.isBlank() && t.getDepartureTime() != null) {
                    try {
                        String tripDate = t.getDepartureTime().toLocalDate().toString();
                        matchDate = tripDate.equals(date.trim());
                    } catch (Exception ignored) {}
                }
                return matchDep && matchArr && matchDate;
            }).toList();
        }
        trips.forEach(this::populateAvailableSeats);
        return trips;
    }

    @Override
    public Trip getTripById(Long id) {
        Trip trip = tripRepository.findById(id).orElseThrow(() -> new CustomException("Trip not found", HttpStatus.NOT_FOUND));
        populateAvailableSeats(trip);
        return trip;
    }

    private void populateAvailableSeats(Trip trip) {
        if (trip == null) return;
        trip.setAvailableSeats(tripBookingAvailabilityService.getAvailableSeatCount(trip));
        trip.setWebBookingOpen(tripBookingAvailabilityService.isWebBookingOpen(trip));
        trip.setPosBookingOpen(tripBookingAvailabilityService.isPosBookingOpen(trip));
    }

    @Override
    @Transactional
    public Trip createTrip(TripRequest req) {
        Route route = routeRepository.findById(req.getRouteId())
                .orElseThrow(() -> new CustomException("Route not found with id: " + req.getRouteId(), HttpStatus.NOT_FOUND));
        Vehicle vehicle = vehicleRepository.findById(req.getVehicleId())
                .orElseThrow(() -> new CustomException("Vehicle not found with id: " + req.getVehicleId(), HttpStatus.NOT_FOUND));

        String tripStatus = (req.getStatus() != null && !req.getStatus().isBlank()) ? req.getStatus().toUpperCase() : "PENDING";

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
                .orElseThrow(() -> new CustomException("Trip not found with id: " + id, HttpStatus.NOT_FOUND));
        Route route = routeRepository.findById(req.getRouteId())
                .orElseThrow(() -> new CustomException("Route not found with id: " + req.getRouteId(), HttpStatus.NOT_FOUND));
        Vehicle vehicle = vehicleRepository.findById(req.getVehicleId())
                .orElseThrow(() -> new CustomException("Vehicle not found with id: " + req.getVehicleId(), HttpStatus.NOT_FOUND));

        trip.setRoute(route);
        trip.setVehicle(vehicle);
        trip.setDepartureTime(req.getDepartureTime());
        trip.setPrice(req.getPrice());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            trip.setStatus(req.getStatus().toUpperCase());
        }

        Trip updated = tripRepository.save(trip);
        populateAvailableSeats(updated);
        return updated;
    }

    @Override
    public Trip updateTripStatus(Long id, String status) {
        Trip trip = getTripById(id);
        trip.setStatus(status != null ? status.toUpperCase() : "PENDING");
        return tripRepository.save(trip);
    }
}
