package vn.edu.iuh.nhom01_www.vehicle.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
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
        return vehicleRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @Override
    @Transactional
    public Vehicle createVehicle(VehicleRequest req) {
        String licensePlate = req.getLicensePlate() != null ? req.getLicensePlate().trim() : "";
        if (licensePlate.isEmpty()) {
            throw new CustomException("Biển số xe không được để trống.", HttpStatus.BAD_REQUEST);
        }
        if (vehicleRepository.existsByLicensePlateIgnoreCase(licensePlate)) {
            throw new CustomException("Biển số xe \"" + licensePlate + "\" đã tồn tại trong hệ thống.", HttpStatus.CONFLICT);
        }
        if (req.getCapacity() == null || req.getCapacity() < 1 || req.getCapacity() > 100) {
            throw new CustomException("Số chỗ ngồi (sức chứa) phải từ 1 đến 100.", HttpStatus.BAD_REQUEST);
        }

        String type = (req.getCapacity() <= 24) ? "VIP Cabin"
                : (req.getCapacity() <= 34) ? "VIP Limousine" : "Giường Nằm";

        Vehicle vehicle = Vehicle.builder()
                .licensePlate(licensePlate)
                .capacity(req.getCapacity())
                .type(type)
                .status("ACTIVE")
                .build();
        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        // Auto-configure seats according to vehicle capacity
        try {
            SeatRequest seatReq = new SeatRequest();
            seatReq.setTotalSeats(req.getCapacity());
            seatService.bulkCreateSeats(savedVehicle.getId(), seatReq);
        } catch (Exception ignored) {
            // Ignore if seats already generated
        }

        return savedVehicle;
    }

    @Override
    @Transactional
    public Vehicle updateVehicle(Long id, VehicleRequest req) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new CustomException("Không tìm thấy xe cần cập nhật.", HttpStatus.NOT_FOUND));

        String licensePlate = req.getLicensePlate() != null ? req.getLicensePlate().trim() : "";
        if (licensePlate.isEmpty()) {
            throw new CustomException("Biển số xe không được để trống.", HttpStatus.BAD_REQUEST);
        }
        if (vehicleRepository.existsByLicensePlateIgnoreCaseAndIdNot(licensePlate, id)) {
            throw new CustomException("Biển số xe \"" + licensePlate + "\" đã được sử dụng cho một xe khác.", HttpStatus.CONFLICT);
        }
        if (req.getCapacity() == null || req.getCapacity() < 1 || req.getCapacity() > 100) {
            throw new CustomException("Số chỗ ngồi (sức chứa) phải từ 1 đến 100.", HttpStatus.BAD_REQUEST);
        }

        Integer oldCapacity = vehicle.getCapacity();
        vehicle.setLicensePlate(licensePlate);
        vehicle.setCapacity(req.getCapacity());
        String type = (req.getCapacity() <= 24) ? "VIP Cabin"
                : (req.getCapacity() <= 34) ? "VIP Limousine" : "Giường Nằm";
        vehicle.setType(type);
        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        int currentSeatCount = seatService.getSeatsByVehicleId(savedVehicle.getId()).size();
        if (!req.getCapacity().equals(oldCapacity) || currentSeatCount != req.getCapacity()) {
            SeatRequest seatReq = new SeatRequest();
            seatReq.setTotalSeats(req.getCapacity());
            seatService.bulkCreateSeats(savedVehicle.getId(), seatReq);
        }

        return savedVehicle;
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
