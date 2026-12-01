package vn.edu.iuh.nhom01_www.route.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.route.dto.RouteRequest;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.route.repository.RouteRepository;
import vn.edu.iuh.nhom01_www.route.service.RouteService;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RouteServiceImpl implements RouteService {

    private final RouteRepository routeRepository;
    private final TripRepository tripRepository;

    @Override
    public List<Route> getAllRoutes() {
        return routeRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @Override
    public Route getRouteById(Long id) {
        return routeRepository.findById(id)
                .orElseThrow(() -> new CustomException("Route not found", HttpStatus.NOT_FOUND));
    }

    @Override
    public Route createRoute(RouteRequest req) {
        String dep = req.getDepartureLocation() != null ? req.getDepartureLocation().trim() : "";
        String arr = req.getArrivalLocation() != null ? req.getArrivalLocation().trim() : "";
        validateRouteInput(dep, arr, req, null);

        Route route = Route.builder()
                .departureLocation(dep)
                .arrivalLocation(arr)
                .distanceKm(req.getDistanceKm())
                .durationMinutes(resolveDurationMinutes(req))
                .basePrice(req.getBasePrice())
                .status(true)
                .build();
        return routeRepository.save(route);
    }

    @Override
    public Route updateRoute(Long id, RouteRequest req) {
        Route route = getRouteById(id);
        String dep = req.getDepartureLocation() != null ? req.getDepartureLocation().trim() : "";
        String arr = req.getArrivalLocation() != null ? req.getArrivalLocation().trim() : "";
        validateRouteInput(dep, arr, req, id);

        route.setDepartureLocation(dep);
        route.setArrivalLocation(arr);
        if (req.getDistanceKm() != null) {
            route.setDistanceKm(req.getDistanceKm());
        }
        Integer resolvedDuration = resolveDurationMinutes(req);
        if (resolvedDuration != null) {
            route.setDurationMinutes(resolvedDuration);
        }
        route.setBasePrice(req.getBasePrice());
        return routeRepository.save(route);
    }

    private void validateRouteInput(String dep, String arr, RouteRequest req, Long excludeId) {
        if (dep.isEmpty() || arr.isEmpty()) {
            throw new CustomException("Điểm khởi hành và điểm đến không được để trống.", HttpStatus.BAD_REQUEST);
        }
        if (dep.equalsIgnoreCase(arr)) {
            throw new CustomException("Điểm khởi hành và điểm đến không được trùng nhau.", HttpStatus.BAD_REQUEST);
        }
        routeRepository.findByDepartureLocationIgnoreCaseAndArrivalLocationIgnoreCase(dep, arr)
                .ifPresent(existing -> {
                    if (excludeId == null || !existing.getId().equals(excludeId)) {
                        throw new CustomException(
                                "Tuyến đường " + dep + " ➔ " + arr + " đã tồn tại trong hệ thống.",
                                HttpStatus.CONFLICT
                        );
                    }
                });
        if (req.getDistanceKm() != null && req.getDistanceKm().signum() < 0) {
            throw new CustomException("Cự ly tuyến đường không được âm.", HttpStatus.BAD_REQUEST);
        }
        Integer durationMins = resolveDurationMinutes(req);
        if (durationMins != null && durationMins <= 0) {
            throw new CustomException("Thời gian di chuyển phải lớn hơn 0.", HttpStatus.BAD_REQUEST);
        }
    }

    private Integer resolveDurationMinutes(RouteRequest req) {
        if (req.getDurationMinutes() != null) {
            return req.getDurationMinutes();
        }
        if (req.getDuration() != null) {
            return req.getDuration().multiply(java.math.BigDecimal.valueOf(60))
                    .setScale(0, java.math.RoundingMode.HALF_UP)
                    .intValue();
        }
        return null;
    }

    @Override
    public void deleteRoute(Long id) {
        Route route = getRouteById(id);
        if (tripRepository.existsByRoute_Id(id)) {
            throw new CustomException("Không thể xóa tuyến đường này vì đã có chuyến xe liên kết hoạt động.", HttpStatus.CONFLICT);
        }
        routeRepository.delete(route);
    }
}
