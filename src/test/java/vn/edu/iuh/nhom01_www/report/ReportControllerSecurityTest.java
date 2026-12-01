package vn.edu.iuh.nhom01_www.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import vn.edu.iuh.nhom01_www.report.controller.ReportController;
import vn.edu.iuh.nhom01_www.report.dto.ReportFilter;
import vn.edu.iuh.nhom01_www.report.service.ReportService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(ReportControllerSecurityTest.Config.class)
class ReportControllerSecurityTest {
    @Configuration @EnableMethodSecurity
    static class Config {
        @Bean ReportService service() { return mock(ReportService.class); }
        @Bean ReportController controller(ReportService service) { return new ReportController(service); }
    }
    @Autowired ReportController controller;
    @Autowired ReportService service;
    @BeforeEach void resetMock() { reset(service); }

    @Test @WithMockUser(roles = "CUSTOMER")
    void customerCannotReadReport() {
        assertThrows(AccessDeniedException.class, () -> controller.overview(new ReportFilter(), 0, 10));
        verifyNoInteractions(service);
    }
    @Test @WithMockUser(roles = "STAFF")
    void staffWithoutStatisticsPermissionCannotExport() {
        assertThrows(AccessDeniedException.class, () -> controller.export(new ReportFilter()));
        verifyNoInteractions(service);
    }
    @Test @WithMockUser(authorities = "VIEW_STATISTICS")
    void reportingDoesNotAlsoRequireTicketManagementPermission() {
        var filter = new ReportFilter();
        assertTrue(controller.overview(filter, 0, 10).isSuccess());
        verify(service).overview(filter, 0, 10);
    }
    @Test @WithMockUser(authorities = "VIEW_STATISTICS")
    void exportsRequireSamePermissionAsOverview() {
        var filter = new ReportFilter();
        assertTrue(controller.export(filter).isSuccess());
        verify(service).export(filter);
    }
}
