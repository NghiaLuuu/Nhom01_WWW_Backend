package vn.edu.iuh.nhom01_www.cancelrequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import vn.edu.iuh.nhom01_www.cancelrequest.controller.CancelRequestController;
import vn.edu.iuh.nhom01_www.cancelrequest.dto.ResolveCancelRequestDto;
import vn.edu.iuh.nhom01_www.cancelrequest.service.CancelRequestService;
import vn.edu.iuh.nhom01_www.common.security.service.CurrentUserService;
import vn.edu.iuh.nhom01_www.user.model.Staff;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(CancelRequestControllerSecurityTest.Config.class)
class CancelRequestControllerSecurityTest {
    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean CancelRequestService service() { return mock(CancelRequestService.class); }
        @Bean CurrentUserService currentUser() { return mock(CurrentUserService.class); }
        @Bean CancelRequestController controller(CancelRequestService service, CurrentUserService currentUser) {
            return new CancelRequestController(service, currentUser);
        }
    }
    @Autowired CancelRequestController controller;
    @Autowired CancelRequestService service;
    @Autowired CurrentUserService currentUser;

    @BeforeEach
    void resetMocks() { reset(service, currentUser); }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotReadStaffQueue() {
        assertThrows(AccessDeniedException.class, () -> controller.getPendingRequests("ALL"));
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotResolveRequests() {
        var body = new ResolveCancelRequestDto();
        body.setIsApproved(true);
        assertThrows(AccessDeniedException.class, () -> controller.resolveCancelRequest(1L, body));
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staffCanReadQueue() {
        when(service.getRequests("PENDING")).thenReturn(List.of());
        assertTrue(controller.getPendingRequests("PENDING").getBody().isSuccess());
        verify(service).getRequests("PENDING");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void resolutionUsesActualAuthenticatedStaffId() {
        UUID id = UUID.randomUUID();
        when(currentUser.getCurrentStaff()).thenReturn(Staff.builder().id(id).build());
        var body = new ResolveCancelRequestDto();
        body.setIsApproved(false);
        body.setRejectReason("Thông tin chưa hợp lệ");
        controller.resolveCancelRequest(5L, body);
        verify(service).resolveCancelRequest(5L, id, false, "Thông tin chưa hợp lệ");
    }
}
