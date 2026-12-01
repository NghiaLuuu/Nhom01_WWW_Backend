package vn.edu.iuh.nhom01_www.report.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.iuh.nhom01_www.common.dto.ApiResponse;
import vn.edu.iuh.nhom01_www.report.dto.ReportFilter;
import vn.edu.iuh.nhom01_www.report.dto.ReportResponse;
import vn.edu.iuh.nhom01_www.report.service.ReportService;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;

    @GetMapping("/overview")
    @PreAuthorize("hasAnyAuthority('VIEW_STATISTICS', 'REPORT_VIEW')")
    public ApiResponse<ReportResponse> overview(@ModelAttribute ReportFilter filter,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(reportService.overview(filter, page, size));
    }
    @GetMapping("/export")
    @PreAuthorize("hasAnyAuthority('VIEW_STATISTICS', 'REPORT_EXPORT')")
    public ApiResponse<ReportResponse.Export> export(@ModelAttribute ReportFilter filter) {
        return ApiResponse.success(reportService.export(filter));
    }
}
