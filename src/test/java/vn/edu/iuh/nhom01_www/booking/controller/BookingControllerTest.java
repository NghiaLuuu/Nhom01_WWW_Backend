package vn.edu.iuh.nhom01_www.booking.controller;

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
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.service.BookingService;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.common.exception.GlobalExceptionHandler;
import vn.edu.iuh.nhom01_www.common.security.service.CurrentUserService;
import vn.edu.iuh.nhom01_www.user.model.Customer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BookingControllerTest {

    private MockMvc mockMvc;

    @Mock
    private BookingService bookingService;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private BookingController bookingController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(bookingController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createBookingSuccessReturns200() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer customer = Customer.builder().id(customerId).email("khach@vexe.vn").build();
        Booking booking = Booking.builder()
                .id(55L)
                .status("PENDING_PAYMENT")
                .totalPrice(new BigDecimal("320000"))
                .build();

        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(bookingService.createBooking(customerId, 122L, java.util.List.of(270L))).thenReturn(booking);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tripId\": 122, \"seatIds\": [270]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(55))
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"));
    }

    @Test
    void createBookingRejectsEmptySeatIdsWith400() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tripId\": 122, \"seatIds\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createBookingReturns409WhenSeatAlreadyHeld() throws Exception {
        UUID customerId = UUID.randomUUID();
        Customer customer = Customer.builder().id(customerId).email("khach@vexe.vn").build();
        when(currentUserService.getCurrentCustomer()).thenReturn(customer);
        when(bookingService.createBooking(customerId, 122L, java.util.List.of(270L)))
                .thenThrow(new CustomException("Ghế đang được người khác giữ", HttpStatus.CONFLICT));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tripId\": 122, \"seatIds\": [270]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getBookingByIdNotFoundReturns404() throws Exception {
        when(currentUserService.isStaffOrAdmin()).thenReturn(true);
        when(bookingService.getBookingById(999L, null))
                .thenThrow(new CustomException("Booking not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/bookings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }
}
