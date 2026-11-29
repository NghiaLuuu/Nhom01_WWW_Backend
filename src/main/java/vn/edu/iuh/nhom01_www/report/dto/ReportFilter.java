package vn.edu.iuh.nhom01_www.report.dto;

import lombok.Data;

@Data
public class ReportFilter {
    private String from;
    private String to;
    private Long routeId;
    private String status = "ALL";
    private String paymentMethod = "ALL";
    private String groupBy = "DAY";
}
