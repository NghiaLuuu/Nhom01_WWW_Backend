package vn.edu.iuh.nhom01_www.chatbot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import vn.edu.iuh.nhom01_www.chatbot.controller.ChatbotController;
import vn.edu.iuh.nhom01_www.chatbot.dto.ChatbotRequest;
import vn.edu.iuh.nhom01_www.chatbot.service.ChatbotService;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(ChatbotControllerSecurityTest.Config.class)
class ChatbotControllerSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        ChatbotService chatbotService() {
            return mock(ChatbotService.class);
        }

        @Bean
        ChatbotController chatbotController(ChatbotService chatbotService) {
            return new ChatbotController(chatbotService);
        }
    }

    @Autowired
    ChatbotController controller;

    @Autowired
    ChatbotService chatbotService;

    @BeforeEach
    void resetMock() {
        reset(chatbotService);
    }

    @Test
    @WithAnonymousUser
    void guestCannotUseChatbotAsk() {
        var req = new ChatbotRequest();
        req.setQuestion("Xe đi Đà Lạt");
        assertThrows(AccessDeniedException.class, () -> controller.ask(req));
        verifyNoInteractions(chatbotService);
    }

    @Test
    @WithAnonymousUser
    void guestCannotUseChatbotBookingAssistant() {
        var req = new ChatbotRequest();
        req.setQuestion("Đặt 1 vé đi Đà Lạt");
        assertThrows(AccessDeniedException.class, () -> controller.bookingAssistant(req));
        verifyNoInteractions(chatbotService);
    }

    @Test
    @WithAnonymousUser
    void guestCannotUseChatbotCancellationAssistant() {
        var req = new ChatbotRequest();
        req.setQuestion("Hủy vé");
        assertThrows(AccessDeniedException.class, () -> controller.cancellationAssistant(req));
        verifyNoInteractions(chatbotService);
    }

    @Test
    @WithMockUser(username = "customer@vexe.vn", roles = "CUSTOMER")
    void customerCanUseChatbotAskButCannotIngestVectors() {
        var req = new ChatbotRequest();
        req.setQuestion("Xe Sài Gòn đi Đà Lạt");
        when(chatbotService.ask(eq(req), anyString())).thenReturn(Map.of("answer", "OK"));

        var res = controller.ask(req);
        assertTrue(res.getBody().isSuccess());

        assertThrows(AccessDeniedException.class, () -> controller.ingest());
        verify(chatbotService, never()).ingestAll();
    }

    @Test
    @WithMockUser(username = "admin@vexe.vn", roles = "ADMIN")
    void adminCanIngestVectors() {
        when(chatbotService.ingestAll()).thenReturn(mock(vn.edu.iuh.nhom01_www.aivector.VectorIngestionReport.class));
        var res = controller.ingest();
        assertTrue(res.getBody().isSuccess());
        verify(chatbotService).ingestAll();
    }
}
