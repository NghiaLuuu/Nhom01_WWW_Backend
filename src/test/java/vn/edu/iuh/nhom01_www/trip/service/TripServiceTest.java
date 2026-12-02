package vn.edu.iuh.nhom01_www.trip.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.route.repository.RouteRepository;
import vn.edu.iuh.nhom01_www.trip.dto.TripRequest;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;
import vn.edu.iuh.nhom01_www.trip.service.impl.TripServiceImpl;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;
import vn.edu.iuh.nhom01_www.trip.service.TripBookingAvailabilityService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TripBookingAvailabilityService availabilityService;
    @Mock
    private RouteRepository routeRepository;
    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private TripServiceImpl tripService;

    @Test
    void createTripSavesRequestedDetailsAndDefaultsStatusToPending() {
        Route route = Route.builder().id(1L).build();
        Vehicle vehicle = Vehicle.builder().id(2L).build();
        LocalDateTime departureTime = LocalDateTime.of(2026, 12, 10, 8, 30);
        TripRequest request = request(1L, 2L, departureTime, "250000", null);

        when(routeRepository.findById(1L)).thenReturn(Optional.of(route));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle));
        when(tripRepository.save(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Trip created = tripService.createTrip(request);

        assertSame(route, created.getRoute());
        assertSame(vehicle, created.getVehicle());
        assertEquals(departureTime, created.getDepartureTime());
        assertEquals(new BigDecimal("250000"), created.getPrice());
        assertEquals("PENDING", created.getStatus());
        verify(tripRepository).save(created);
    }

    @Test
    void createTripReturnsNotFoundWhenRouteDoesNotExist() {
        when(routeRepository.findById(99L)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> tripService.createTrip(request(99L, 2L, LocalDateTime.now(), "250000", null))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("Route not found", exception.getMessage());
        verifyNoInteractions(vehicleRepository, tripRepository);
    }

    @Test
    void updateTripChangesFieldsAndStatus() {
        Route route = Route.builder().id(1L).build();
        Route updatedRoute = Route.builder().id(3L).build();
        Vehicle vehicle = Vehicle.builder().id(2L).build();
        Vehicle updatedVehicle = Vehicle.builder().id(4L).build();
        Trip existing = Trip.builder()
                .id(5L)
                .route(route)
                .vehicle(vehicle)
                .departureTime(LocalDateTime.of(2026, 12, 10, 8, 30))
                .price(new BigDecimal("250000"))
                .status("PENDING")
                .build();
        TripRequest request = request(3L, 4L, LocalDateTime.of(2026, 12, 11, 9, 0), "300000", "RUNNING");

        when(tripRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(routeRepository.findById(3L)).thenReturn(Optional.of(updatedRoute));
        when(vehicleRepository.findById(4L)).thenReturn(Optional.of(updatedVehicle));
        when(tripRepository.save(existing)).thenReturn(existing);

        Trip updated = tripService.updateTrip(5L, request);

        assertSame(updatedRoute, updated.getRoute());
        assertSame(updatedVehicle, updated.getVehicle());
        assertEquals(request.getDepartureTime(), updated.getDepartureTime());
        assertEquals(new BigDecimal("300000"), updated.getPrice());
        assertEquals("RUNNING", updated.getStatus());
        verify(tripRepository).save(existing);
    }

    @Test
    void updateTripPreservesStatusWhenRequestOmitsIt() {
        Trip existing = Trip.builder().id(5L).status("RUNNING").build();
        Route route = Route.builder().id(1L).build();
        Vehicle vehicle = Vehicle.builder().id(2L).build();
        TripRequest request = request(1L, 2L, LocalDateTime.of(2026, 12, 11, 9, 0), "300000", null);

        when(tripRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(routeRepository.findById(1L)).thenReturn(Optional.of(route));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle));
        when(tripRepository.save(existing)).thenReturn(existing);

        Trip updated = tripService.updateTrip(5L, request);

        assertEquals("RUNNING", updated.getStatus());
    }

    @Test
    void createTripRejectsAsymmetricScheduleOverlapOnSameVehicle() {
        Route longRoute = Route.builder().id(1L).durationMinutes(480).build(); // 8 hours
        Route shortRoute = Route.builder().id(2L).durationMinutes(120).build(); // 2 hours
        Vehicle vehicle = Vehicle.builder().id(5L).licensePlate("51B-888.88").build();

        Trip existingLongTrip = Trip.builder()
                .id(50L)
                .route(longRoute)
                .vehicle(vehicle)
                .departureTime(LocalDateTime.of(2027, 7, 1, 10, 0)) // 10:00 -> 18:00
                .status("PENDING")
                .build();

        when(routeRepository.findById(2L)).thenReturn(Optional.of(shortRoute));
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(vehicle));
        when(tripRepository.findActiveTripsByVehicleId(5L, null)).thenReturn(List.of(existingLongTrip));

        TripRequest overlappingShort = request(2L, 5L, LocalDateTime.of(2027, 7, 1, 14, 0), "200000", "PENDING");
        CustomException ex = assertThrows(CustomException.class, () -> tripService.createTrip(overlappingShort));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(tripRepository, never()).save(any());
    }

    @Test
    void updateTripStatusBlocksInvalidTransitionsAndBadValues() {
        Trip completed = Trip.builder().id(10L).status("COMPLETED").build();
        when(tripRepository.findById(10L)).thenReturn(Optional.of(completed));
        CustomException completedEx = assertThrows(CustomException.class,
                () -> tripService.updateTripStatus(10L, "RUNNING"));
        assertEquals(HttpStatus.CONFLICT, completedEx.getStatus());

        Trip running = Trip.builder().id(11L).status("RUNNING").build();
        when(tripRepository.findById(11L)).thenReturn(Optional.of(running));
        CustomException revertEx = assertThrows(CustomException.class,
                () -> tripService.updateTripStatus(11L, "PENDING"));
        assertEquals(HttpStatus.CONFLICT, revertEx.getStatus());

        CustomException badStatusEx = assertThrows(CustomException.class,
                () -> tripService.updateTripStatus(11L, "UNKNOWN"));
        assertEquals(HttpStatus.BAD_REQUEST, badStatusEx.getStatus());
    }

    @Test
    void searchTripsReturnsEmptyForPastDateWithoutFallingBackToFutureTrips() {
        List<Trip> results = tripService.searchTrips("TP.HCM", "Đà Lạt", "2020-01-01");
        assertTrue(results.isEmpty());
        verifyNoInteractions(tripRepository);

        List<Trip> dateOnlyPast = tripService.searchTrips(null, null, "2020-01-01");
        assertTrue(dateOnlyPast.isEmpty());
        verifyNoInteractions(tripRepository);
    }

    @Test
    void searchTripsFiltersExactFutureDateWithoutFallingBack() {
        String futureDate = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(5).toString();
        when(tripRepository.searchByRouteAndDate(eq("TP.HCM"), eq("Đà Lạt"), any(), any(), any()))
                .thenReturn(List.of());

        List<Trip> results = tripService.searchTrips("TP.HCM", "Đà Lạt", futureDate);

        assertTrue(results.isEmpty());
        verify(tripRepository).searchByRouteAndDate(eq("TP.HCM"), eq("Đà Lạt"), any(), any(), any());
        verify(tripRepository, never()).searchByRoute(any(), any(), any(), any());
    }

    private TripRequest request(Long routeId, Long vehicleId, LocalDateTime departureTime, String price, String status) {
        TripRequest request = new TripRequest();
        request.setRouteId(routeId);
        request.setVehicleId(vehicleId);
        request.setDepartureTime(departureTime);
        request.setPrice(new BigDecimal(price));
        request.setStatus(status);
        return request;
    }
}
