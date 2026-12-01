package vn.edu.iuh.nhom01_www.ticket.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.common.exception.GlobalExceptionHandler;
import vn.edu.iuh.nhom01_www.ticket.dto.SeatAvailabilityDto;
import vn.edu.iuh.nhom01_www.ticket.model.Ticket;
import vn.edu.iuh.nhom01_www.ticket.service.TicketService;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TicketControllerTest {

    private MockMvc mockMvc;

    @Mock
    private TicketService ticketService;

    @InjectMocks
    private TicketController ticketController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(ticketController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getSeatAvailabilityReturnsBookedAndLockedIds() throws Exception {
        SeatAvailabilityDto dto = SeatAvailabilityDto.builder()
                .bookedSeatIds(List.of(10L, 11L))
                .lockedSeatIds(List.of(12L))
                .build();
        when(ticketService.getSeatAvailability(122L)).thenReturn(dto);

        mockMvc.perform(get("/api/tickets/seat-availability/122"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.bookedSeatIds[0]").value(10))
                .andExpect(jsonPath("$.data.lockedSeatIds[0]").value(12));
    }

    @Test
    void getTicketByCodeReturns200() throws Exception {
        Ticket ticket = Ticket.builder().id(1L).ticketCode("VX123456").status("ISSUED").build();
        when(ticketService.getTicketByCode("VX123456")).thenReturn(ticket);

        mockMvc.perform(get("/api/tickets/code/VX123456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.ticketCode").value("VX123456"));
    }

    @Test
    void getTicketByCodeNotFoundReturns404() throws Exception {
        when(ticketService.getTicketByCode("INVALID"))
                .thenThrow(new CustomException("Ticket not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/tickets/code/INVALID"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }
}
