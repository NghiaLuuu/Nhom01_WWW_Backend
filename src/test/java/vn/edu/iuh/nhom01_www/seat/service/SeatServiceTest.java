package vn.edu.iuh.nhom01_www.seat.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.seat.dto.SeatRequest;
import vn.edu.iuh.nhom01_www.seat.model.Seat;
import vn.edu.iuh.nhom01_www.seat.repository.SeatRepository;
import vn.edu.iuh.nhom01_www.seat.service.impl.SeatServiceImpl;
import vn.edu.iuh.nhom01_www.ticket.repository.TicketRepository;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeatServiceTest {

    @Mock
    private SeatRepository seatRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private SeatServiceImpl seatService;

    @Test
    void bulkCreateSeatsSplits45SeatsInto23LowerAnd22UpperAndSyncsVehicle() {
        Vehicle vehicle = Vehicle.builder().id(5L).capacity(34).type("VIP Limousine").build();
        SeatRequest req = new SeatRequest();
        req.setTotalSeats(45);

        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(vehicle));
        when(seatRepository.findByVehicleId(5L)).thenReturn(List.of());
        when(seatRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<Seat> created = seatService.bulkCreateSeats(5L, req);

        assertEquals(45, created.size());
        assertEquals(23, created.stream().filter(s -> s.getFloor() == 1).count());
        assertEquals(22, created.stream().filter(s -> s.getFloor() == 2).count());
        assertEquals("A23", created.get(22).getSeatName());
        assertEquals("B01", created.get(23).getSeatName());
        assertEquals(45, vehicle.getCapacity());
        assertEquals("Giường Nằm", vehicle.getType());
        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void bulkCreateSeatsRejectsInvalidSeatCountAndMissingVehicle() {
        SeatRequest invalid = new SeatRequest();
        invalid.setTotalSeats(101);
        CustomException badEx = assertThrows(CustomException.class, () -> seatService.bulkCreateSeats(1L, invalid));
        assertEquals(HttpStatus.BAD_REQUEST, badEx.getStatus());

        SeatRequest valid = new SeatRequest();
        valid.setTotalSeats(22);
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
        CustomException notFoundEx = assertThrows(CustomException.class, () -> seatService.bulkCreateSeats(99L, valid));
        assertEquals(HttpStatus.NOT_FOUND, notFoundEx.getStatus());
    }

    @Test
    void bulkCreateSeatsBlocksRegenerationWhenVehicleHasIssuedTickets() {
        Vehicle vehicle = Vehicle.builder().id(5L).build();
        SeatRequest req = new SeatRequest();
        req.setTotalSeats(34);

        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(vehicle));
        when(seatRepository.findByVehicleId(5L)).thenReturn(List.of(Seat.builder().id(1L).seatName("A01").build()));
        when(ticketRepository.existsBySeat_Vehicle_Id(5L)).thenReturn(true);

        CustomException ex = assertThrows(CustomException.class, () -> seatService.bulkCreateSeats(5L, req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(seatRepository, never()).deleteAll(any());
        verify(seatRepository, never()).saveAll(any());
    }

    @Test
    void bulkCreateSeatsReplacesExistingSeatsSafelyWhenNoTicketsExist() {
        Vehicle vehicle = Vehicle.builder().id(5L).build();
        Seat oldSeat = Seat.builder().id(1L).seatName("A01").build();
        SeatRequest req = new SeatRequest();
        req.setTotalSeats(22);

        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(vehicle));
        when(seatRepository.findByVehicleId(5L)).thenReturn(List.of(oldSeat));
        when(ticketRepository.existsBySeat_Vehicle_Id(5L)).thenReturn(false);
        when(seatRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<Seat> created = seatService.bulkCreateSeats(5L, req);

        assertEquals(22, created.size());
        assertEquals("VIP Cabin", vehicle.getType());
        verify(seatRepository).deleteAll(List.of(oldSeat));
        verify(seatRepository).flush();
    }
}
