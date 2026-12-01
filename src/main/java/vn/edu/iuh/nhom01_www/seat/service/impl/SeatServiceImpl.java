package vn.edu.iuh.nhom01_www.seat.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.seat.dto.SeatRequest;
import vn.edu.iuh.nhom01_www.seat.model.Seat;
import vn.edu.iuh.nhom01_www.seat.repository.SeatRepository;
import vn.edu.iuh.nhom01_www.seat.service.SeatService;
import vn.edu.iuh.nhom01_www.ticket.repository.TicketRepository;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SeatServiceImpl implements SeatService {
    private final SeatRepository seatRepository;
    private final VehicleRepository vehicleRepository;
    private final TicketRepository ticketRepository;

    @Override
    public List<Seat> getSeatsByVehicleId(Long vehicleId) {
        return seatRepository.findByVehicleId(vehicleId);
    }

    @Override
    @Transactional
    public List<Seat> bulkCreateSeats(Long vehicleId, SeatRequest request) {
        if (request == null || request.getTotalSeats() == null || request.getTotalSeats() < 1 || request.getTotalSeats() > 100) {
            throw new CustomException("Số lượng ghế phải từ 1 đến 100.", HttpStatus.BAD_REQUEST);
        }

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new CustomException("Không tìm thấy xe.", HttpStatus.NOT_FOUND));

        List<Seat> existing = seatRepository.findByVehicleId(vehicleId);
        if (!existing.isEmpty()) {
            if (ticketRepository.existsBySeat_Vehicle_Id(vehicleId)) {
                throw new CustomException(
                        "Không thể thay đổi số lượng hoặc sơ đồ ghế vì xe này đã có vé được phát hành.",
                        HttpStatus.CONFLICT
                );
            }
            seatRepository.deleteAll(existing);
            seatRepository.flush();
        }

        int totalSeats = request.getTotalSeats();
        List<Seat> seats = new ArrayList<>();
        int lowerDeckCapacity = (totalSeats == 45) ? 23 : (totalSeats + 1) / 2;
        for (int i = 1; i <= totalSeats; i++) {
            boolean lowerDeck = i <= lowerDeckCapacity;
            String prefix = lowerDeck ? "A" : "B";
            int num = lowerDeck ? i : (i - lowerDeckCapacity);
            String seatName = prefix + String.format("%02d", num);
            int floor = lowerDeck ? 1 : 2;
            seats.add(Seat.builder().vehicle(vehicle).seatName(seatName).floor(floor).build());
        }

        // Sync vehicle capacity and type with the configured seat count
        vehicle.setCapacity(totalSeats);
        String type = (totalSeats <= 24) ? "VIP Cabin"
                : (totalSeats <= 34) ? "VIP Limousine" : "Giường Nằm";
        vehicle.setType(type);
        vehicleRepository.save(vehicle);

        return seatRepository.saveAll(seats);
    }
}
