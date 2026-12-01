package vn.edu.iuh.nhom01_www.vehicle.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.seat.dto.SeatRequest;
import vn.edu.iuh.nhom01_www.seat.service.SeatService;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;
import vn.edu.iuh.nhom01_www.vehicle.dto.VehicleRequest;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;
import vn.edu.iuh.nhom01_www.vehicle.repository.VehicleRepository;
import vn.edu.iuh.nhom01_www.vehicle.service.VehicleService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleServiceImpl implements VehicleService {

    private final VehicleRepository vehicleRepository;
    private final SeatService seatService;
    private final TripRepository tripRepository;

    @Override
    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    @Override
    @Transactional
    public Vehicle createVehicle(VehicleRequest req) {
        String type = (req.getCapacity() != null && req.getCapacity() <= 24) ? "VIP Cabin"
                : (req.getCapacity() != null && req.getCapacity() <= 34) ? "VIP Limousine" : "Giường Nằm";

        Vehicle vehicle = Vehicle.builder()
                .licensePlate(req.getLicensePlate())
                .capacity(req.getCapacity())
                .type(type)
                .status("ACTIVE")
                .build();
        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        // Auto-configure seats according to vehicle capacity
        if (req.getCapacity() != null && req.getCapacity() > 0) {
            try {
                SeatRequest seatReq = new SeatRequest();
                seatReq.setTotalSeats(req.getCapacity());
                seatService.bulkCreateSeats(savedVehicle.getId(), seatReq);
            } catch (Exception ignored) {
                // Ignore if seats already generated
            }
        }

        return savedVehicle;
    }

    @Override
    @Transactional
    public Vehicle updateVehicle(Long id, VehicleRequest req) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new CustomException("Vehicle not found", HttpStatus.NOT_FOUND));
        vehicle.setLicensePlate(req.getLicensePlate());
        vehicle.setCapacity(req.getCapacity());
        if (req.getCapacity() != null) {
            String type = (req.getCapacity() <= 24) ? "VIP Cabin"
                    : (req.getCapacity() <= 34) ? "VIP Limousine" : "Giường Nằm";
            vehicle.setType(type);
        }
        return vehicleRepository.save(vehicle);
    }

    @Override
    @Transactional
    public void deleteVehicle(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new CustomException("Vehicle not found", HttpStatus.NOT_FOUND));

        if (tripRepository.existsByVehicle_Id(id)) {
            throw new CustomException("Không thể xóa xe này vì đang được phân công cho chuyến xe hoạt động.", HttpStatus.CONFLICT);
        }

        vehicleRepository.delete(vehicle);
    }
}
