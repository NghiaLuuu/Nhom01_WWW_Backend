package vn.edu.iuh.nhom01_www.trip.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.common.exception.GlobalExceptionHandler;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.trip.service.TripService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TripControllerTest {

    private MockMvc mockMvc;

    @Mock
    private TripService tripService;

    @InjectMocks
    private TripController tripController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(tripController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void searchTripsReturns200() throws Exception {
        Trip trip = Trip.builder()
                .id(1L)
                .departureTime(LocalDateTime.of(2026, 12, 10, 9, 0))
                .price(new BigDecimal("250000"))
                .status("PENDING")
                .build();
        when(tripService.searchTrips("TP.HCM", "Đà Lạt", null)).thenReturn(List.of(trip));

        mockMvc.perform(get("/api/trips/search")
                        .param("departureLocation", "TP.HCM")
                        .param("arrivalLocation", "Đà Lạt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(1));
    }

    @Test
    void createTripValidReturns200() throws Exception {
        Trip saved = Trip.builder()
                .id(10L)
                .departureTime(LocalDateTime.of(2026, 12, 12, 8, 30))
                .price(new BigDecimal("280000"))
                .status("PENDING")
                .build();
        when(tripService.createTrip(any())).thenReturn(saved);

        String body = """
                {
                  "routeId": 1,
                  "vehicleId": 2,
                  "departureTime": "2026-12-12T08:30:00",
                  "price": 280000,
                  "status": "PENDING"
                }
                """;

        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(10));
    }

    @Test
    void createTripRejectsInvalidPriceWith400() throws Exception {
        String body = """
                {
                  "routeId": 1,
                  "vehicleId": 2,
                  "departureTime": "2026-12-12T08:30:00",
                  "price": 0,
                  "status": "PENDING"
                }
                """;

        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getTripNotFoundReturns404() throws Exception {
        when(tripService.getTripById(999L))
                .thenThrow(new CustomException("Trip not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/trips/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Trip not found"));
    }

    @Test
    void deleteTripNotFoundReturns404() throws Exception {
        doThrow(new CustomException("Trip not found", HttpStatus.NOT_FOUND))
                .when(tripService).deleteTrip(999L);

        mockMvc.perform(delete("/api/trips/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }
}
