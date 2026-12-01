package vn.edu.iuh.nhom01_www.vehicle.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.seat.dto.SeatRequest;
import vn.edu.iuh.nhom01_www.seat.model.Seat;
import vn.edu.iuh.nhom01_www.seat.service.SeatService;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;
import vn.edu.iuh.nhom01_www.vehicle.dto.VehicleRequest;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;
import vn.edu.iuh.nhom01_www.vehicle.service.impl.VehicleServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private SeatService seatService;

    @Mock
    private TripRepository tripRepository;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    @Test
    void createVehicleAssignsTypeByCapacityAndGeneratesSeats() {
        VehicleRequest req = request("  51B-456.78 ", 45);
        when(vehicleRepository.existsByLicensePlateIgnoreCase("51B-456.78")).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> {
            Vehicle v = inv.getArgument(0);
            v.setId(15L);
            return v;
        });

        Vehicle saved = vehicleService.createVehicle(req);

        assertEquals("51B-456.78", saved.getLicensePlate());
        assertEquals("Giường Nằm", saved.getType());
        assertEquals("ACTIVE", saved.getStatus());
        verify(seatService).bulkCreateSeats(eq(15L), argThat(s -> Integer.valueOf(45).equals(s.getTotalSeats())));
    }

    @Test
    void createVehicleRejectsDuplicatePlateAndInvalidCapacity() {
        when(vehicleRepository.existsByLicensePlateIgnoreCase("51B-111.11")).thenReturn(true);
        CustomException dupEx = assertThrows(CustomException.class,
                () -> vehicleService.createVehicle(request("51B-111.11", 34)));
        assertEquals(HttpStatus.CONFLICT, dupEx.getStatus());

        when(vehicleRepository.existsByLicensePlateIgnoreCase("51B-222.22")).thenReturn(false);
        CustomException lowEx = assertThrows(CustomException.class,
                () -> vehicleService.createVehicle(request("51B-222.22", 0)));
        assertEquals(HttpStatus.BAD_REQUEST, lowEx.getStatus());

        CustomException highEx = assertThrows(CustomException.class,
                () -> vehicleService.createVehicle(request("51B-222.22", 101)));
        assertEquals(HttpStatus.BAD_REQUEST, highEx.getStatus());
    }

    @Test
    void updateVehicleRegeneratesSeatsWhenCapacityChanges() {
        Vehicle existing = Vehicle.builder()
                .id(20L)
                .licensePlate("51B-000.20")
                .capacity(22)
                .type("VIP Cabin")
                .build();
        when(vehicleRepository.findById(20L)).thenReturn(Optional.of(existing));
        when(vehicleRepository.existsByLicensePlateIgnoreCaseAndIdNot("51B-000.20", 20L)).thenReturn(false);
        when(vehicleRepository.save(existing)).thenReturn(existing);
        when(seatService.getSeatsByVehicleId(20L)).thenReturn(List.of(new Seat(), new Seat()));

        Vehicle updated = vehicleService.updateVehicle(20L, request("51B-000.20", 34));

        assertEquals(34, updated.getCapacity());
        assertEquals("VIP Limousine", updated.getType());
        verify(seatService).bulkCreateSeats(eq(20L), any(SeatRequest.class));
    }

    @Test
    void deleteVehicleBlocksWhenAssignedToTripAndDeletesWhenUnused() {
        Vehicle existing = Vehicle.builder().id(9L).build();
        when(vehicleRepository.findById(9L)).thenReturn(Optional.of(existing));
        when(tripRepository.existsByVehicle_Id(9L)).thenReturn(true);

        CustomException ex = assertThrows(CustomException.class, () -> vehicleService.deleteVehicle(9L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(vehicleRepository, never()).delete(any());

        when(tripRepository.existsByVehicle_Id(9L)).thenReturn(false);
        vehicleService.deleteVehicle(9L);
        verify(vehicleRepository).delete(existing);
    }

    private VehicleRequest request(String plate, Integer capacity) {
        VehicleRequest req = new VehicleRequest();
        req.setLicensePlate(plate);
        req.setCapacity(capacity);
        return req;
    }
}
