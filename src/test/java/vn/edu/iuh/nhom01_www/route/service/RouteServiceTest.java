package vn.edu.iuh.nhom01_www.route.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.route.dto.RouteRequest;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.route.repository.RouteRepository;
import vn.edu.iuh.nhom01_www.route.service.impl.RouteServiceImpl;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private TripRepository tripRepository;

    @InjectMocks
    private RouteServiceImpl routeService;

    @Test
    void createRouteTrimsNamesAndConvertsLegacyDurationHours() {
        RouteRequest req = request("  TP.HCM  ", "  Đà Lạt ", "280000", "300", null, "5.5");
        when(routeRepository.findByDepartureLocationIgnoreCaseAndArrivalLocationIgnoreCase("TP.HCM", "Đà Lạt"))
                .thenReturn(Optional.empty());
        when(routeRepository.save(any(Route.class))).thenAnswer(inv -> inv.getArgument(0));

        Route saved = routeService.createRoute(req);

        assertEquals("TP.HCM", saved.getDepartureLocation());
        assertEquals("Đà Lạt", saved.getArrivalLocation());
        assertEquals(330, saved.getDurationMinutes());
        assertEquals(new BigDecimal("300"), saved.getDistanceKm());
        assertTrue(Boolean.TRUE.equals(saved.getStatus()));
    }

    @Test
    void createRouteRejectsSameDepartureAndArrivalCaseInsensitive() {
        RouteRequest req = request("Sài Gòn", "sài gòn", "150000", "100", 120, null);

        CustomException ex = assertThrows(CustomException.class, () -> routeService.createRoute(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(routeRepository, never()).save(any());
    }

    @Test
    void createRouteRejectsDuplicateRouteConflict() {
        RouteRequest req = request("TP.HCM", "Cần Thơ", "160000", "170", 200, null);
        when(routeRepository.findByDepartureLocationIgnoreCaseAndArrivalLocationIgnoreCase("TP.HCM", "Cần Thơ"))
                .thenReturn(Optional.of(Route.builder().id(10L).build()));

        CustomException ex = assertThrows(CustomException.class, () -> routeService.createRoute(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(routeRepository, never()).save(any());
    }

    @Test
    void createRouteRejectsNegativeDistanceAndNonPositiveDuration() {
        RouteRequest negDist = request("A", "B", "100000", "-5", 60, null);
        when(routeRepository.findByDepartureLocationIgnoreCaseAndArrivalLocationIgnoreCase("A", "B"))
                .thenReturn(Optional.empty());

        CustomException distEx = assertThrows(CustomException.class, () -> routeService.createRoute(negDist));
        assertEquals(HttpStatus.BAD_REQUEST, distEx.getStatus());

        RouteRequest zeroDur = request("A", "B", "100000", "100", 0, null);
        CustomException durEx = assertThrows(CustomException.class, () -> routeService.createRoute(zeroDur));
        assertEquals(HttpStatus.BAD_REQUEST, durEx.getStatus());
    }

    @Test
    void updateRoutePreservesExistingDistanceAndDurationWhenOmitted() {
        Route existing = Route.builder()
                .id(7L)
                .departureLocation("TP.HCM")
                .arrivalLocation("Vũng Tàu")
                .distanceKm(new BigDecimal("110"))
                .durationMinutes(150)
                .basePrice(new BigDecimal("180000"))
                .status(true)
                .build();
        RouteRequest req = request("TP.HCM", "Vũng Tàu", "200000", null, null, null);

        when(routeRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(routeRepository.findByDepartureLocationIgnoreCaseAndArrivalLocationIgnoreCase("TP.HCM", "Vũng Tàu"))
                .thenReturn(Optional.of(existing));
        when(routeRepository.save(existing)).thenReturn(existing);

        Route updated = routeService.updateRoute(7L, req);

        assertEquals(new BigDecimal("110"), updated.getDistanceKm());
        assertEquals(150, updated.getDurationMinutes());
        assertEquals(new BigDecimal("200000"), updated.getBasePrice());
    }

    @Test
    void deleteRouteBlocksWhenTripsExistAndDeletesWhenUnused() {
        Route existing = Route.builder().id(8L).build();
        when(routeRepository.findById(8L)).thenReturn(Optional.of(existing));
        when(tripRepository.existsByRoute_Id(8L)).thenReturn(true);

        CustomException ex = assertThrows(CustomException.class, () -> routeService.deleteRoute(8L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(routeRepository, never()).delete(any());

        when(tripRepository.existsByRoute_Id(8L)).thenReturn(false);
        routeService.deleteRoute(8L);
        verify(routeRepository).delete(existing);
    }

    private RouteRequest request(String dep, String arr, String price, String distKm, Integer durationMinutes, String durationHours) {
        RouteRequest req = new RouteRequest();
        req.setDepartureLocation(dep);
        req.setArrivalLocation(arr);
        req.setBasePrice(new BigDecimal(price));
        if (distKm != null) req.setDistanceKm(new BigDecimal(distKm));
        req.setDurationMinutes(durationMinutes);
        if (durationHours != null) req.setDuration(new BigDecimal(durationHours));
        return req;
    }
}
