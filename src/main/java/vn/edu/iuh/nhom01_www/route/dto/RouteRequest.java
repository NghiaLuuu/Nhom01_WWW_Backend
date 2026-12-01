package vn.edu.iuh.nhom01_www.route.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RouteRequest {
    @NotBlank
    private String departureLocation;

    @NotBlank
    private String arrivalLocation;

    @NotNull
    @DecimalMin("1")
    private BigDecimal basePrice;

    @JsonAlias("distance")
    private BigDecimal distanceKm;

    private Integer durationMinutes;

    // Optional duration in hours for legacy clients sending `duration`
    private BigDecimal duration;
}
