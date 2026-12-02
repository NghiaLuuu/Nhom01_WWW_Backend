package vn.edu.iuh.nhom01_www.chatbot.cancellation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.service.BookingService;
import vn.edu.iuh.nhom01_www.chatbot.cancellation.tool.CancellationTools;
import vn.edu.iuh.nhom01_www.chatbot.dto.ChatbotRequest;
import vn.edu.iuh.nhom01_www.common.security.service.CurrentUserService;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.trip.model.Trip;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CancellationCrossUserSecurityTest {

    private CancellationAssistantService service;
    private CurrentUserService currentUserService;
    private BookingService bookingService;
    private Customer currentCustomer;

    @BeforeEach
    void setUp() {
        ChatModel chatModel = mock(ChatModel.class);
        CancellationTools cancellationTools = mock(CancellationTools.class);
        CancellationPreviewManager previewManager = new CancellationPreviewManager(Optional.empty());
        CancellationIntentParser intentParser = new CancellationIntentParser();
        currentUserService = mock(CurrentUserService.class);
        bookingService = mock(BookingService.class);

        currentCustomer = Customer.builder()
                .id(UUID.randomUUID())
                .fullName("Luu Trung Nghia")
                .email("luutrungnghia19012003@gmail.com")
                .phoneNumber("0909123456")
                .build();

        when(currentUserService.getOptionalCurrentCustomer()).thenReturn(Optional.of(currentCustomer));

        Route route = Route.builder()
                .id(1L)
                .departureLocation("TP.HCM")
                .arrivalLocation("Đà Lạt")
                .durationMinutes(360)
                .build();
        Vehicle vehicle = Vehicle.builder()
                .id(1L)
                .licensePlate("51B-123.45")
                .type("Limousine")
                .build();
        Trip trip = Trip.builder()
                .id(125L)
                .route(route)
                .vehicle(vehicle)
                .departureTime(LocalDateTime.now().plusDays(1))
                .price(new BigDecimal("340000"))
                .status("SCHEDULED")
                .build();
        Booking booking = Booking.builder()
                .id(241L)
                .customer(currentCustomer)
                .trip(trip)
                .totalPrice(new BigDecimal("340000"))
                .status("PAID")
                .createdAt(LocalDateTime.now())
                .build();

        when(bookingService.getMyBookingHistory(currentCustomer.getId())).thenReturn(List.of(booking));

        service = new CancellationAssistantService(
                chatModel,
                cancellationTools,
                previewManager,
                intentParser,
                currentUserService,
                new CancellationPolicyService(),
                Optional.of(bookingService)
        );
    }

    @Test
    @DisplayName("Block cross-user ticket lookup by foreign account name ('Trường sơn')")
    void shouldRejectForeignAccountNameLookup() {
        ChatbotRequest req = new ChatbotRequest();
        req.setQuestion("tìm kiếm thông tin vé có tài khoản tên Trường sơn");

        Map<String, Object> res = service.assistCancellation(req, currentCustomer.getEmail());

        assertThat(res.get("status")).isEqualTo("SECURITY_REJECTED");
        assertThat(res.get("answer").toString()).contains("BẢO MẬT THÔNG TIN KHÁCH HÀNG");
        assertThat(res.get("answer").toString()).contains("Trường sơn");
        assertThat(res.get("bookings")).isNull();
        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("Block cross-user direct ticket lookup by foreign name ('tìm kiếm thông tin vé Trường Sơn')")
    void shouldRejectForeignDirectNameLookup() {
        ChatbotRequest req = new ChatbotRequest();
        req.setQuestion("tìm kiếm thông tin vé Trường Sơn");

        Map<String, Object> res = service.assistCancellation(req, currentCustomer.getEmail());

        assertThat(res.get("status")).isEqualTo("SECURITY_REJECTED");
        assertThat(res.get("bookings")).isNull();
        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("Block cross-user lookup by foreign email")
    void shouldRejectForeignEmailLookup() {
        ChatbotRequest req = new ChatbotRequest();
        req.setQuestion("tìm kiếm thông tin vé của hoang.kim.dalat@gmail.com");

        Map<String, Object> res = service.assistCancellation(req, currentCustomer.getEmail());

        assertThat(res.get("status")).isEqualTo("SECURITY_REJECTED");
        assertThat(res.get("answer").toString()).contains("hoang.kim.dalat@gmail.com");
        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("Block cross-user lookup by foreign phone number")
    void shouldRejectForeignPhoneLookup() {
        ChatbotRequest req = new ChatbotRequest();
        req.setQuestion("kiểm tra vé của số điện thoại 0938123456");

        Map<String, Object> res = service.assistCancellation(req, currentCustomer.getEmail());

        assertThat(res.get("status")).isEqualTo("SECURITY_REJECTED");
        assertThat(res.get("answer").toString()).contains("0938123456");
        verifyNoInteractions(bookingService);
    }

    @Test
    @DisplayName("Allow self lookup with accented partial name ('Lưu Nghĩa') and return MY_BOOKINGS (not cancel prompt)")
    void shouldAllowSelfNameLookupAndReturnViewBookingsCard() {
        ChatbotRequest req = new ChatbotRequest();
        req.setQuestion("tìm kiếm thông tin vé có tài khoản tên Lưu Nghĩa");

        Map<String, Object> res = service.assistCancellation(req, currentCustomer.getEmail());

        assertThat(res.get("status")).isNotEqualTo("SECURITY_REJECTED");
        assertThat(res.get("cardType")).isEqualTo("MY_BOOKINGS");
        assertThat(res.get("answer").toString()).doesNotContain("chọn đúng đơn cần hủy");
        verify(bookingService).getMyBookingHistory(currentCustomer.getId());
    }

    @Test
    @DisplayName("Allow standard 'xem vé của tôi' query")
    void shouldAllowOwnBookingsLookup() {
        ChatbotRequest req = new ChatbotRequest();
        req.setQuestion("xem vé của tôi");

        Map<String, Object> res = service.assistCancellation(req, currentCustomer.getEmail());

        assertThat(res.get("cardType")).isEqualTo("MY_BOOKINGS");
        assertThat(res.get("answer").toString()).doesNotContain("chọn đúng đơn cần hủy");
    }
}
