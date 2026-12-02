package vn.edu.iuh.nhom01_www.common.service;

import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import vn.edu.iuh.nhom01_www.common.util.QRCodeGenerator;

import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    @DisplayName("Booking confirmation email builds rich HTML with full trip details and inline PNG QR codes")
    void shouldBuildRichBookingEmailWithInlineQrCodes() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        EmailService emailService = new EmailService(mailSender);
        ReflectionTestUtils.setField(emailService, "fromEmail", "luutrungnghia11@gmail.com");

        String qr1 = QRCodeGenerator.generateQRCodeBase64("TICKET:VX17962184681911|BOOKING:241|SEAT:A1|PRICE:320000", 300, 300);
        String qr2 = QRCodeGenerator.generateQRCodeBase64("TICKET:VX17962184681912|BOOKING:241|SEAT:A2|PRICE:320000", 300, 300);

        EmailService.BookingEmailPayload payload = EmailService.BookingEmailPayload.builder()
                .toEmail("luutrungnghia19012003@gmail.com")
                .customerName("Luu Trung Nghia")
                .customerPhone("0909123456")
                .bookingId(241L)
                .bookingCode("VX241BOOKING")
                .departure("Hà Nội")
                .destination("Sapa")
                .departureTime("22:00 - 02/12/2026")
                .arrivalTime("03:30 - 03/12/2026")
                .licensePlate("29B-888.99")
                .vehicleType("Limousine VIP")
                .seatNames("A1, A2")
                .totalPrice("640.000")
                .paymentMethod("VNPAY")
                .transactionId("TXN_241_TEST")
                .tickets(List.of(
                        EmailService.TicketEmailItem.builder()
                                .ticketCode("VX17962184681911")
                                .seatName("A1")
                                .priceFormatted("320.000")
                                .qrCodeBase64(qr1)
                                .build(),
                        EmailService.TicketEmailItem.builder()
                                .ticketCode("VX17962184681912")
                                .seatName("A2")
                                .priceFormatted("320.000")
                                .qrCodeBase64(qr2)
                                .build()
                ))
                .build();

        emailService.sendBookingConfirmationEmailInternal(payload);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(captor.capture());

        MimeMessage sent = captor.getValue();
        sent.saveChanges();
        assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("luutrungnghia19012003@gmail.com");
        assertThat(sent.getSubject()).contains("#241");

        StringBuilder htmlBuilder = new StringBuilder();
        int[] inlineImageCount = {0};
        extractMimeParts(sent.getContent(), htmlBuilder, inlineImageCount);

        String html = htmlBuilder.toString();
        assertThat(html).contains("Luu Trung Nghia");
        assertThat(html).contains("VX241BOOKING");
        assertThat(html).contains("Hà Nội");
        assertThat(html).contains("Sapa");
        assertThat(html).contains("22:00 - 02/12/2026");
        assertThat(html).contains("03:30 - 03/12/2026");
        assertThat(html).contains("29B-888.99");
        assertThat(html).contains("640.000 VNĐ");
        assertThat(html).contains("VX17962184681911");
        assertThat(html).contains("VX17962184681912");
        assertThat(html).contains("cid:ticket-qr-0");
        assertThat(html).contains("cid:ticket-qr-1");
        assertThat(inlineImageCount[0]).isEqualTo(2);
    }

    private void extractMimeParts(Object content, StringBuilder htmlOut, int[] inlineImageCount) throws Exception {
        if (content instanceof String s) {
            htmlOut.append(s);
        } else if (content instanceof Multipart mp) {
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart part = mp.getBodyPart(i);
                String ct = part.getContentType().toLowerCase();
                if (ct.contains("image/png")) {
                    inlineImageCount[0]++;
                } else {
                    extractMimeParts(part.getContent(), htmlOut, inlineImageCount);
                }
            }
        }
    }
}
