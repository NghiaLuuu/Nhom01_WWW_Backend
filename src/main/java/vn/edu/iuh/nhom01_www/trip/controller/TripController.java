package vn.edu.iuh.nhom01_www.trip.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.iuh.nhom01_www.common.dto.ApiResponse;
import vn.edu.iuh.nhom01_www.trip.dto.TripRequest;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.trip.service.TripService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
@Tag(name = "Trips", description = "Quản lý lịch khởi hành và tìm kiếm chuyến xe")
public class TripController {

    private final TripService tripService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('TRIP_VIEW', 'TRIP_CREATE', 'TRIP_UPDATE', 'TRIP_DELETE', 'TRIP_MANAGE', 'TICKET_VIEW', 'TICKET_CREATE', 'TICKET_UPDATE', 'TICKET_MANAGE', 'MANAGE_TICKET')")
    public ResponseEntity<ApiResponse<List<Trip>>> getAllTrips(@RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", tripService.getAllTrips(limit)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Trip>>> searchTrips(
            @RequestParam(required = false) String departureLocation,
            @RequestParam(required = false) String arrivalLocation,
            @RequestParam(required = false) String date) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", tripService.searchTrips(departureLocation, arrivalLocation, date)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Trip>> getTripById(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", tripService.getTripById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('TRIP_CREATE', 'TRIP_MANAGE')")
    public ResponseEntity<ApiResponse<Trip>> createTrip(@Valid @RequestBody TripRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Trip created successfully", tripService.createTrip(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('TRIP_UPDATE', 'TRIP_MANAGE')")
    public ResponseEntity<ApiResponse<Trip>> updateTrip(@PathVariable Long id, @Valid @RequestBody TripRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Trip updated successfully", tripService.updateTrip(id, request)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('TRIP_UPDATE', 'TRIP_MANAGE', 'TICKET_UPDATE', 'TICKET_MANAGE')")
    public ResponseEntity<ApiResponse<Trip>> updateTripStatus(@PathVariable Long id, @RequestBody Map<String, String> statusBody) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Status updated successfully", tripService.updateTripStatus(id, statusBody.get("status"))));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('TRIP_DELETE', 'TRIP_MANAGE')")
    public ResponseEntity<ApiResponse<Void>> deleteTrip(@PathVariable Long id) {
        tripService.deleteTrip(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Trip deleted successfully", null));
    }
}
