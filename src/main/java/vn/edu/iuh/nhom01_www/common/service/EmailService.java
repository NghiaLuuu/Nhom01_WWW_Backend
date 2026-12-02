package vn.edu.iuh.nhom01_www.common.service;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Getter
    @Builder
    public static class TicketEmailItem {
        private final String ticketCode;
        private final String seatName;
        private final String priceFormatted;
        private final String qrCodeBase64;
    }

    @Getter
    @Builder
    public static class BookingEmailPayload {
        private final String toEmail;
        private final String customerName;
        private final String customerPhone;
        private final Long bookingId;
        private final String bookingCode;
        private final String departure;
        private final String destination;
        private final String departureTime;
        private final String arrivalTime;
        private final String licensePlate;
        private final String vehicleType;
        private final String seatNames;
        private final String totalPrice;
        private final String paymentMethod;
        private final String transactionId;
        private final List<TicketEmailItem> tickets;
    }

    @Async
    public void sendOtpEmail(String toEmail, String otp) {
        try {
            var message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (fromEmail != null && !fromEmail.isBlank()) {
                helper.setFrom(fromEmail, "VEXE - Vé Xe Điện Tử");
            }
            helper.setTo(toEmail);
            helper.setSubject("Mã xác thực OTP - Đăng ký tài khoản");
            helper.setText("Chào bạn,\n\nMã xác thực OTP của bạn là: " + otp + "\n\nMã này sẽ hết hạn trong 5 phút.\n\nTrân trọng,\nĐội ngũ hỗ trợ.");

            mailSender.send(message);
            log.info("[EmailService] Sent OTP email to {}", toEmail);
        } catch (Exception e) {
            log.error("[EmailService] Failed to send OTP email to {}: {}", toEmail, e.getMessage(), e);
        }
    }

    @Async
    public void sendBookingConfirmationEmail(String toEmail, String customerName, Long bookingId,
                                             String departure, String destination, String departureTime,
                                             String licensePlate, String vehicleType, String seatNames,
                                             String totalPrice, List<String> ticketCodes) {
        List<TicketEmailItem> items = new ArrayList<>();
        if (ticketCodes != null) {
            for (String code : ticketCodes) {
                items.add(TicketEmailItem.builder().ticketCode(code).build());
            }
        }
        sendBookingConfirmationEmailInternal(BookingEmailPayload.builder()
                .toEmail(toEmail)
                .customerName(customerName)
                .bookingId(bookingId)
                .departure(departure)
                .destination(destination)
                .departureTime(departureTime)
                .licensePlate(licensePlate)
                .vehicleType(vehicleType)
                .seatNames(seatNames)
                .totalPrice(totalPrice)
                .tickets(items)
                .build());
    }

    @Async
    public void sendBookingConfirmationEmail(BookingEmailPayload payload) {
        sendBookingConfirmationEmailInternal(payload);
    }

    void sendBookingConfirmationEmailInternal(BookingEmailPayload payload) {
        if (payload == null || payload.getToEmail() == null || payload.getToEmail().isBlank()) {
            log.warn("[EmailService] Skipping booking confirmation email: missing recipient email");
            return;
        }
        try {
            var message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    "UTF-8"
            );
            if (fromEmail != null && !fromEmail.isBlank()) {
                helper.setFrom(fromEmail, "VEXE - Vé Xe Điện Tử");
            }
            helper.setTo(payload.getToEmail());
            helper.setSubject("[VEXE] Xác nhận đặt vé điện tử thành công - Đơn hàng #" + payload.getBookingId());

            List<TicketEmailItem> tickets = payload.getTickets() != null ? payload.getTickets() : Collections.emptyList();
            Map<String, byte[]> inlineQrMap = new LinkedHashMap<>();
            StringBuilder ticketCardsHtml = new StringBuilder();

            for (int i = 0; i < tickets.size(); i++) {
                TicketEmailItem item = tickets.get(i);
                String cid = "ticket-qr-" + i;
                byte[] qrBytes = decodeQrPngBytes(item.getQrCodeBase64());
                if (qrBytes != null && qrBytes.length > 0) {
                    inlineQrMap.put(cid, qrBytes);
                }

                String seatBadge = (item.getSeatName() != null && !item.getSeatName().isBlank())
                        ? "<span style='display:inline-block;background:#dcfce7;color:#166534;padding:2px 10px;border-radius:12px;font-weight:bold;font-size:12px;'>Ghế " + escapeHtml(item.getSeatName()) + "</span>"
                        : "";
                String priceLine = (item.getPriceFormatted() != null && !item.getPriceFormatted().isBlank())
                        ? "<div style='font-size:13px;color:#475569;margin-top:4px;'>Giá vé: <strong>" + escapeHtml(item.getPriceFormatted()) + " VNĐ</strong></div>"
                        : "";
                String qrHtml = inlineQrMap.containsKey(cid)
                        ? "<div style='margin-top:10px;text-align:center;'><img src='cid:" + cid + "' alt='QR Vé " + escapeHtml(item.getTicketCode()) + "' width='150' height='150' style='border:1px solid #cbd5e1;border-radius:8px;padding:4px;background:#ffffff;'/><div style='font-size:11px;color:#64748b;margin-top:4px;'>Mã QR soát vé chính thức</div></div>"
                        : "";

                ticketCardsHtml.append("<div style='border:1px solid #dbeafe;background:#f8fafc;border-radius:8px;padding:12px 14px;margin-bottom:10px;'>")
                        .append("<div style='display:flex;justify-content:space-between;align-items:center;'>")
                        .append("<div style='font-size:14px;font-weight:bold;color:#1e40af;'>Mã vé: ").append(escapeHtml(item.getTicketCode())).append("</div>")
                        .append(seatBadge)
                        .append("</div>")
                        .append(priceLine)
                        .append(qrHtml)
                        .append("</div>");
            }

            String bookingCodeRow = (payload.getBookingCode() != null && !payload.getBookingCode().isBlank())
                    ? "<p style='margin: 4px 0;'><strong>Mã đặt vé:</strong> <span style='color:#1e40af;font-weight:bold;'>" + escapeHtml(payload.getBookingCode()) + "</span></p>"
                    : "";
            String phoneRow = (payload.getCustomerPhone() != null && !payload.getCustomerPhone().isBlank())
                    ? "<p style='margin: 4px 0;'><strong>Số điện thoại:</strong> " + escapeHtml(payload.getCustomerPhone()) + "</p>"
                    : "";
            String arrivalRow = (payload.getArrivalTime() != null && !payload.getArrivalTime().isBlank())
                    ? "<p style='margin: 4px 0;'><strong>Dự kiến đến:</strong> " + escapeHtml(payload.getArrivalTime()) + "</p>"
                    : "";
            String paymentRow = (payload.getPaymentMethod() != null && !payload.getPaymentMethod().isBlank())
                    ? "<p style='margin: 4px 0;'><strong>Thanh toán:</strong> " + escapeHtml(payload.getPaymentMethod())
                      + ((payload.getTransactionId() != null && !payload.getTransactionId().isBlank())
                         ? " (Mã GD: " + escapeHtml(payload.getTransactionId()) + ")" : "")
                      + "</p>"
                    : "";

            String htmlContent = """
                <div style="font-family: Arial, sans-serif; line-height: 1.6; color: #1e293b; max-width: 620px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 10px; overflow: hidden;">
                    <div style="background-color: #2563eb; color: #ffffff; padding: 20px; text-align: center;">
                        <h2 style="margin: 0; font-size: 20px;">VEXE - Vé Xe Điện Tử</h2>
                        <p style="margin: 6px 0 0 0; font-size: 14px;">Xác nhận đặt vé và thanh toán thành công</p>
                    </div>
                    <div style="padding: 24px;">
                        <p style="margin-top: 0;">Kính gửi quý khách <strong>%s</strong>,</p>
                        <p>Đơn đặt vé <strong>#%d</strong> của quý khách đã được xác nhận và phát hành vé điện tử thành công. Dưới đây là thông tin chi tiết chuyến đi:</p>

                        <div style="background-color: #f8fafc; border-left: 4px solid #2563eb; padding: 16px; margin: 18px 0; border-radius: 6px;">
                            %s
                            <p style="margin: 4px 0;"><strong>Hành khách:</strong> %s (%s)</p>
                            %s
                            <p style="margin: 4px 0;"><strong>Tuyến đường:</strong> %s &rarr; %s</p>
                            <p style="margin: 4px 0;"><strong>Khởi hành dự kiến:</strong> %s</p>
                            %s
                            <p style="margin: 4px 0;"><strong>Phương tiện:</strong> %s (%s)</p>
                            <p style="margin: 4px 0;"><strong>Vị trí ghế:</strong> <span style="color: #059669; font-weight: bold;">%s</span> (%d vé)</p>
                            %s
                            <p style="margin: 8px 0 0 0;"><strong>Tổng thanh toán:</strong> <span style="color: #dc2626; font-weight: bold; font-size: 16px;">%s VNĐ</span></p>
                        </div>

                        <div>
                            <h4 style="margin: 0 0 10px 0; color: #0f172a;">Thông tin vé điện tử &amp; Mã QR lên xe:</h4>
                            %s
                        </div>

                        <p style="font-size: 13px; color: #64748b; margin-top: 20px;">
                            * Quý khách vui lòng có mặt tại bến xe trước giờ xuất bến 30 phút và xuất trình mã vé hoặc mã QR đính kèm trong email này (hoặc trong mục <strong>Vé của tôi</strong> trên ứng dụng VEXE) cho nhân viên soát vé.
                        </p>
                    </div>
                    <div style="background-color: #f1f5f9; padding: 14px; text-align: center; font-size: 12px; color: #64748b;">
                        Hệ thống đặt vé xe trực tuyến VEXE. Chúc quý khách có một chuyến đi thượng lộ bình an!
                    </div>
                </div>
                """.formatted(
                    escapeHtml(payload.getCustomerName() != null ? payload.getCustomerName() : "Quý khách"),
                    payload.getBookingId(),
                    bookingCodeRow,
                    escapeHtml(payload.getCustomerName() != null ? payload.getCustomerName() : "Quý khách"),
                    escapeHtml(payload.getToEmail()),
                    phoneRow,
                    escapeHtml(payload.getDeparture() != null ? payload.getDeparture() : ""),
                    escapeHtml(payload.getDestination() != null ? payload.getDestination() : ""),
                    escapeHtml(payload.getDepartureTime() != null ? payload.getDepartureTime() : "N/A"),
                    arrivalRow,
                    escapeHtml(payload.getVehicleType() != null ? payload.getVehicleType() : "Tiêu chuẩn"),
                    escapeHtml(payload.getLicensePlate() != null ? payload.getLicensePlate() : "N/A"),
                    escapeHtml(payload.getSeatNames() != null ? payload.getSeatNames() : ""),
                    Math.max(tickets.size(), 1),
                    paymentRow,
                    escapeHtml(payload.getTotalPrice() != null ? payload.getTotalPrice() : "0"),
                    ticketCardsHtml.toString()
            );

            // IMPORTANT: setText MUST be called BEFORE addInline for CID images to bind properly
            helper.setText(htmlContent, true);
            for (Map.Entry<String, byte[]> entry : inlineQrMap.entrySet()) {
                helper.addInline(entry.getKey(), new ByteArrayResource(entry.getValue()), "image/png");
            }

            mailSender.send(message);
            log.info("[EmailService] Sent booking confirmation email to {} for booking #{} ({} tickets, {} inline QR)",
                    payload.getToEmail(), payload.getBookingId(), tickets.size(), inlineQrMap.size());
        } catch (Exception e) {
            log.error("[EmailService] Failed to send booking confirmation email to {} for booking #{}: {}",
                    payload.getToEmail(), payload.getBookingId(), e.getMessage(), e);
        }
    }

    private byte[] decodeQrPngBytes(String qrCodeBase64) {
        if (qrCodeBase64 == null || qrCodeBase64.isBlank()) {
            return null;
        }
        String trimmed = qrCodeBase64.trim();
        String base64Part = trimmed;
        int commaIdx = trimmed.indexOf(',');
        if (trimmed.startsWith("data:image/") && commaIdx > 0) {
            base64Part = trimmed.substring(commaIdx + 1);
        } else if (trimmed.startsWith("QR_")) {
            return null;
        }
        try {
            return Base64.getDecoder().decode(base64Part);
        } catch (IllegalArgumentException e) {
            log.debug("[EmailService] Skipping invalid Base64 QR image: {}", e.getMessage());
            return null;
        }
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
