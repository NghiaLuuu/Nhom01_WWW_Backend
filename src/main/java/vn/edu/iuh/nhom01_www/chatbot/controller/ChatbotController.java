package vn.edu.iuh.nhom01_www.chatbot.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.iuh.nhom01_www.common.dto.ApiResponse;
import vn.edu.iuh.nhom01_www.chatbot.dto.ChatbotRequest;
import vn.edu.iuh.nhom01_www.chatbot.service.ChatbotService;
import vn.edu.iuh.nhom01_www.common.audit.annotation.Auditable;

@RestController
@RequestMapping("/api/chatbot")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ChatbotController {

    private final ChatbotService chatbotService;

    @PostMapping("/ask")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'STAFF')")
    @Auditable(action = "CHATBOT_ASK", entityName = "Chatbot")
    public ResponseEntity<ApiResponse<Object>> ask(@RequestBody ChatbotRequest request) {
        String currentUserEmail = "ANONYMOUS";
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            currentUserEmail = auth.getName();
        }
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", chatbotService.ask(request, currentUserEmail)));
    }

    @PostMapping("/booking-assistant")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'STAFF')")
    @Auditable(action = "CHATBOT_BOOKING_ASSISTANT", entityName = "Chatbot")
    public ResponseEntity<ApiResponse<Object>> bookingAssistant(@RequestBody ChatbotRequest request) {
        String currentUserEmail = "ANONYMOUS";
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            currentUserEmail = auth.getName();
        }
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", chatbotService.assistBooking(request, currentUserEmail)));
    }

    @PostMapping("/cancellation-assistant")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'STAFF')")
    @Auditable(action = "CHATBOT_CANCELLATION_ASSISTANT", entityName = "Chatbot")
    public ResponseEntity<ApiResponse<Object>> cancellationAssistant(@RequestBody ChatbotRequest request) {
        String currentUserEmail = "ANONYMOUS";
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            currentUserEmail = auth.getName();
        }
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", chatbotService.assistCancellation(request, currentUserEmail)));
    }

    @PostMapping("/ingest")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Auditable(action = "CHATBOT_INGEST_VECTORS", entityName = "Chatbot")
    public ResponseEntity<ApiResponse<Object>> ingest() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Đã hoàn thành nạp vector thành công", chatbotService.ingestAll()));
    }
}
