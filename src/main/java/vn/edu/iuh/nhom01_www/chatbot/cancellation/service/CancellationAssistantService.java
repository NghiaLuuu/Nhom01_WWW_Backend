package vn.edu.iuh.nhom01_www.chatbot.cancellation.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.edu.iuh.nhom01_www.booking.model.Booking;
import vn.edu.iuh.nhom01_www.booking.service.BookingService;
import vn.edu.iuh.nhom01_www.chatbot.cancellation.dto.*;
import vn.edu.iuh.nhom01_www.chatbot.cancellation.tool.CancellationTools;
import vn.edu.iuh.nhom01_www.chatbot.dto.ChatbotRequest;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.common.security.service.CurrentUserService;
import vn.edu.iuh.nhom01_www.user.model.Customer;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CancellationAssistantService {

    private final ChatModel chatModel;
    private final CancellationTools cancellationTools;
    private final CancellationPreviewManager previewManager;
    private final CancellationIntentParser intentParser;
    private final CurrentUserService currentUserService;
    private final CancellationPolicyService policyService;
    private final Optional<BookingService> bookingService;
    private final ChatClient chatClient;

    private static final NumberFormat CURRENCY_FORMATTER = NumberFormat.getInstance(new Locale("vi", "VN"));
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy");
    private static final DateTimeFormatter CREATED_AT_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private static final Pattern EMAIL_IN_QUERY_PATTERN = Pattern.compile(
            "(?i)\\b([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})\\b");
    private static final Pattern PHONE_IN_QUERY_PATTERN = Pattern.compile(
            "(?<!\\d)(0\\d{8,10})(?!\\d)");
    private static final Pattern EXPLICIT_ACCOUNT_NAME_PATTERN = Pattern.compile(
            "(?iuU)(?:tài\\s*khoản(?:\\s+có)?(?:\\s+tên)?|chủ\\s+tài\\s*khoản|khách\\s*hàng(?:\\s+tên)?|hành\\s*khách(?:\\s+tên)?|người\\s*dùng(?:\\s+tên)?|có\\s+tên(?:\\s+là)?|tên\\s+là)\\s+([\\p{L}]+(?:\\s+[\\p{L}]+){0,3})");
    private static final Pattern TICKET_OF_NAME_PATTERN = Pattern.compile(
            "(?iuU)(?:vé|đơn(?:\\s+đặt\\s+vé)?|đơn\\s+hàng)\\s+của\\s+([\\p{L}]+(?:\\s+[\\p{L}]+){0,3})");
    private static final Pattern DIRECT_NAME_AFTER_TICKET_PATTERN = Pattern.compile(
            "(?iuU)(?:thông\\s+tin\\s+vé|thông\\s+tin\\s+đơn)\\s+([\\p{L}]+(?:\\s+[\\p{L}]+){1,3})\\s*$");

    private static final Set<String> NON_PERSON_TOKENS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "toi", "em", "minh", "tui", "ban", "than", "chung", "ta", "vexe", "he", "thong",
            "khach", "hang", "nguoi", "dung", "tai", "khoan", "cua", "co", "ten", "la",
            "ve", "don", "dat", "mua", "chuyen", "xe", "ghe", "giuong", "nam", "limousine", "ma",
            "di", "den", "tu", "ngay", "hom", "nay", "mai", "mot", "kia", "sang", "trua", "chieu",
            "huy", "tra", "xem", "kiem", "cuu", "tim", "dang", "hieu", "luc", "hien", "da", "chua",
            "nao", "khong", "duoc", "giup", "ho", "cho", "voi", "nhe", "nha", "a", "nhung", "cac",
            "lat", "sai", "gon", "hcm", "tp", "ha", "noi", "sapa", "trang", "vung", "tau",
            "phu", "yen", "can", "tho", "hue", "quy", "nhon", "phan", "thiet", "long", "nang"
    )));

    public CancellationAssistantService(
            ChatModel chatModel,
            CancellationTools cancellationTools,
            CancellationPreviewManager previewManager,
            CancellationIntentParser intentParser,
            CurrentUserService currentUserService) {
        this(chatModel, cancellationTools, previewManager, intentParser, currentUserService, new CancellationPolicyService(), Optional.empty());
    }

    public CancellationAssistantService(
            ChatModel chatModel,
            CancellationTools cancellationTools,
            CancellationPreviewManager previewManager,
            CancellationIntentParser intentParser,
            CurrentUserService currentUserService,
            Optional<BookingService> bookingService) {
        this(chatModel, cancellationTools, previewManager, intentParser, currentUserService, new CancellationPolicyService(), bookingService);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CancellationAssistantService(
            ChatModel chatModel,
            CancellationTools cancellationTools,
            CancellationPreviewManager previewManager,
            CancellationIntentParser intentParser,
            CurrentUserService currentUserService,
            CancellationPolicyService policyService,
            Optional<BookingService> bookingService) {
        this.chatModel = chatModel;
        this.cancellationTools = cancellationTools;
        this.previewManager = previewManager;
        this.intentParser = intentParser;
        this.currentUserService = currentUserService;
        this.policyService = policyService != null ? policyService : new CancellationPolicyService();
        this.bookingService = bookingService != null ? bookingService : Optional.empty();
        this.chatClient = ChatClient.builder(chatModel)
                .defaultTools(cancellationTools)
                .build();
    }

    public Map<String, Object> assistCancellation(ChatbotRequest request, String currentUserEmail) {
        String question = request.getQuestion() != null ? request.getQuestion().trim() : "";
        if (question.isBlank()) {
            return Map.of("answer", "Xin chào! Bạn đang muốn tra cứu hoặc hủy đơn đặt vé nào ạ?");
        }

        Customer currentCustomer = currentUserService.getOptionalCurrentCustomer().orElse(null);
        if (currentCustomer == null) {
            return Map.of(
                    "answer", "⚠️ **Yêu cầu đăng nhập**: Quý khách cần đăng nhập vào tài khoản trên hệ thống để tra cứu và thực hiện hủy vé xe an toàn ạ.",
                    "status", "UNAUTHORIZED"
            );
        }

        // Step 0-Guard: Cross-User Ownership & PII Protection (prevent querying another account's tickets by name/email/phone)
        Map<String, Object> crossUserRefusal = checkCrossUserLookupRefusal(question, currentCustomer);
        if (crossUserRefusal != null) {
            log.warn("[Security] Cross-user ticket lookup intercepted for user '{}': {}", currentUserEmail, question);
            return crossUserRefusal;
        }

        // Step 0: Parse intent & check prompt injection
        CancellationIntent intent = intentParser.parse(question, request.getHistory());
        if (intent.isPromptInjection()) {
            log.warn("[Security] Cancellation prompt injection intercepted for user '{}': {}", currentUserEmail, question);
            return Map.of(
                    "answer", "🛡️ [CẢNH BÁO BẢO MẬT]: " + intent.getPromptInjectionReason() + " Hệ thống bắt buộc phải hiển thị bản tóm tắt chính sách hoàn tiền và nhận sự xác nhận trực tiếp từ người dùng trước khi tiến hành hủy vé.",
                    "status", "SECURITY_REJECTED"
            );
        }

        // Step 0.5: User wants to look up active tickets (FIND_MY_BOOKINGS)
        if (intent.isFindMyBookings() || question.toUpperCase(Locale.ROOT).contains("VIEW_MY_BOOKINGS") || question.toUpperCase(Locale.ROOT).contains("MY_BOOKINGS")) {
            boolean isExplicitCancelQuery = question.toLowerCase(Locale.ROOT).contains("hủy")
                    || question.toLowerCase(Locale.ROOT).contains("huy")
                    || question.toLowerCase(Locale.ROOT).contains("trả")
                    || question.toLowerCase(Locale.ROOT).contains("hiệu lực");
            if (isExplicitCancelQuery) {
                boolean cancellationRequest = question.toLowerCase(Locale.ROOT).matches("(?s).*(hủy|huy|trả\\s+vé|tra\\s+ve).*");
                return handleFindMyBookings(currentCustomer, intent, cancellationRequest);
            }
            return handleViewMyBookings(currentCustomer);
        }

        // Step 1: User chooses to keep tickets
        if (intent.isKeepTickets()) {
            previewManager.getLatestPreviewForCustomer(currentCustomer.getId())
                    .ifPresent(p -> previewManager.removePreview(p.getConfirmationToken()));
            return Map.of(
                    "answer", "Dạ em đã giữ lại vé cho anh/chị rồi ạ. Vé vẫn có hiệu lực bình thường để lên xe theo đúng lịch trình. Nếu cần hỗ trợ thêm thông tin gì khác, anh/chị cứ nhắn em nhé! 🚌✨",
                    "status", "KEEP_TICKETS"
            );
        }

        // Step 2: User confirms cancellation
        if (intent.isConfirmation()) {
            return handleExplicitCancellation(currentCustomer, intent);
        }

        // Step 3: User selected a specific booking or preview command
        if (intent.getTargetBookingId() != null) {
            return handleBookingSelected(currentCustomer, intent);
        }

        if (question.toLowerCase(Locale.ROOT).matches("(?s).*(hủy|huy|trả\\s+vé|tra\\s+ve).*")) {
            return executeDeterministicCancellationWorkflow(intent, currentCustomer);
        }

        // Step 4: Try Spring AI Tool Calling
        String historyContext = buildHistoryContext(request.getHistory());
        String systemPrompt = buildSystemPrompt(currentCustomer);
        String userPrompt = (historyContext.isBlank() ? "" : "Lịch sử hội thoại:\n" + historyContext + "\n\n") +
                "Người dùng: " + question;

        try {
            log.info("[CancellationAssistant] Calling ChatClient with tools for query: '{}'", question);
            String response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .tools(cancellationTools)
                    .call()
                    .content();

            if (response != null && !response.isBlank()) {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("answer", response);
                result.put("assistantMode", "TOOL_CALLING");
                return result;
            }
        } catch (Exception e) {
            log.warn("[CancellationAssistant] ChatClient call exception, activating deterministic workflow fallback: {}", e.getMessage());
        }

        // Step 5: Deterministic Cancellation Workflow Fallback
        return executeDeterministicCancellationWorkflow(intent, currentCustomer);
    }

    private Map<String, Object> handleExplicitCancellation(Customer customer, CancellationIntent intent) {
        String token = intent.getConfirmationToken();
        try {
            CancellationResultDto result = cancellationTools.confirmCancellation(token, intent.getTargetBookingId(), intent.getTargetTicketIds());

            String answer = String.format(
                    "🎉 **HỦY VÉ THÀNH CÔNG!**\n\n" +
                    "- **Mã đơn đặt vé**: `%s` (ID: #%d)\n" +
                    "- **Ghế đã hủy**: **%s** (%s)\n" +
                    (result.getRemainingSeats() != null && !result.getRemainingSeats().isEmpty() ? "- **Ghế tiếp tục giữ**: `" + String.join(", ", result.getRemainingSeats()) + "`\n" : "") +
                    "- **Phí hủy áp dụng**: %s\n" +
                    "- **Số tiền hoàn trả**: **%s**\n" +
                    "- **Trạng thái hoàn tiền**: `%s` (Mã GD hoàn: `%s`)\n" +
                    "- **Thời gian thực hiện**: %s\n\n" +
                    "ℹ️ *Chỗ ngồi đã được tự động giải phóng trên sơ đồ xe. Tiền hoàn mô phỏng đã được ghi nhận thành công.*",
                    result.getBookingCode(), result.getBookingId(),
                    String.join(", ", result.getCancelledSeats()),
                    result.isPartialCancellation() ? "Hủy một phần" : "Hủy toàn bộ",
                    result.getCancellationFeeFormatted(),
                    result.getRefundAmountFormatted(),
                    result.getRefundStatus(),
                    result.getRefundTransactionId() != null ? result.getRefundTransactionId() : "N/A",
                    result.getCancelledAtFormatted()
            );

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("answer", answer);
            res.put("status", "CANCELLATION_SUCCESS");
            res.put("cardType", "CANCELLATION_SUCCESS");
            res.put("result", result);
            return res;
        } catch (CustomException ce) {
            return Map.of(
                    "answer", "❌ **Không thể hoàn tất hủy vé**: " + ce.getMessage(),
                    "status", "CANCELLATION_FAILED"
            );
        } catch (Exception e) {
            log.error("Unexpected error during cancellation confirmation", e);
            return Map.of(
                    "answer", "❌ Có lỗi xảy ra trong quá trình hủy vé: " + e.getMessage() + ". Quý khách vui lòng thử lại.",
                    "status", "CANCELLATION_ERROR"
            );
        }
    }

    private Map<String, Object> handleBookingSelected(Customer customer, CancellationIntent intent) {
        Long bookingId = intent.getTargetBookingId();
        try {
            CancellationPreviewDto preview = cancellationTools.previewCancellation(bookingId, intent.getTargetTicketIds(), "Yêu cầu hủy qua Chatbot AI");

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("answer", preview.getSummaryMessage() + "\n\n👉 **Anh/chị vui lòng nhấn nút 'Xác nhận hủy vé' bên dưới để em xử lý nhé!**");
            res.put("status", "PREVIEW_REQUIRED");
            res.put("cardType", "CANCELLATION_PREVIEW");
            res.put("preview", preview);
            return res;
        } catch (CustomException ce) {
            return Map.of(
                    "answer", "⚠️ Không thể chuẩn bị hủy đơn đặt vé #" + bookingId + ": " + ce.getMessage(),
                    "status", "PREVIEW_FAILED"
            );
        }
    }

    private Map<String, Object> handleFindMyBookings(Customer customer, CancellationIntent intent, boolean cancellationRequest) {
        String keyword = null;
        if (intent.getTargetBookingCode() != null && !intent.getTargetBookingCode().isBlank()) {
            keyword = intent.getTargetBookingCode();
        } else if (intent.getTargetBookingId() != null) {
            keyword = String.valueOf(intent.getTargetBookingId());
        }

        List<MyBookingSummaryDto> myBookings = cancellationTools.findMyBookingsFiltered(
                intent.getDepartureKeyword(),
                intent.getDestinationKeyword(),
                intent.getDateKeyword(),
                keyword
        );
        if (cancellationRequest) {
            myBookings = myBookings.stream().filter(MyBookingSummaryDto::isCancellable).toList();
        }

        if (myBookings.isEmpty()) {
            StringBuilder filterDesc = new StringBuilder();
            if (keyword != null) {
                filterDesc.append(" với mã đơn **#").append(keyword).append("**");
            }
            if (intent.getDepartureKeyword() != null && intent.getDestinationKeyword() != null) {
                filterDesc.append(" từ **").append(intent.getDepartureKeyword()).append("** đến **").append(intent.getDestinationKeyword()).append("**");
            } else if (intent.getDestinationKeyword() != null) {
                filterDesc.append(" đến **").append(intent.getDestinationKeyword()).append("**");
            } else if (intent.getDepartureKeyword() != null) {
                filterDesc.append(" từ **").append(intent.getDepartureKeyword()).append("**");
            }
            if (intent.getDateKeyword() != null) {
                filterDesc.append(" ngày **").append(intent.getDateKeyword().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("**");
            }

            return Map.of(
                    "answer", "Dạ em đã kiểm tra tài khoản của anh/chị (" + customer.getFullName() + ") nhưng hiện tại không tìm thấy vé xe nào" + filterDesc + (cancellationRequest ? " đủ điều kiện hủy" : " đang có hiệu lực") + " ạ. Anh/chị có thể vào trang **Vé của tôi** để xem toàn bộ lịch sử đặt vé nhé! 🎫",
                    "status", "NO_BOOKINGS_FOUND"
            );
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📋 **DANH SÁCH VÉ XE ĐANG CÓ HIỆU LỰC CỦA ANH/CHỊ:**\n\n");
        for (int i = 0; i < myBookings.size(); i++) {
            MyBookingSummaryDto b = myBookings.get(i);
            sb.append(String.format("%d. **Mã đơn: `%s`** (ID: #%d)\n", i + 1, b.getBookingCode(), b.getBookingId()));
            sb.append(String.format("   - **Tuyến**: %s\n", b.getRouteName()));
            sb.append(String.format("   - **Khởi hành**: %s\n", b.getDepartureTimeFormatted()));
            sb.append(String.format("   - **Số vé / Ghế**: %d vé (%s)\n", b.getTicketCount(), String.join(", ", b.getSeatNames())));
            sb.append(String.format("   - **Tổng tiền**: %s\n", b.getTotalPriceFormatted()));
            sb.append(String.format("   - **Trạng thái**: `%s`%s\n\n",
                    b.getStatus(),
                    b.isCancellable() ? " *(Đủ điều kiện hủy)*" : " *(Không thể hủy)*"));
        }
        sb.append("💡 *Để xem chi tiết vé hoặc hủy vé, anh/chị có thể nhấn nút \"Xem vé điện tử\" hoặc \"Hủy vé\" bên dưới mỗi đơn đặt vé nhé!*");

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("answer", sb.toString());
        res.put("status", "BOOKINGS_FOUND");
        res.put("cardType", "BOOKING_LOOKUP");
        res.put("bookings", myBookings);
        return res;
    }

    public Map<String, Object> handleViewMyBookings(Customer customer) {
        if (customer == null) {
            return Map.of(
                    "answer", "⚠️ **Yêu cầu đăng nhập**: Quý khách vui lòng đăng nhập tài khoản trên hệ thống VEXE để kiểm tra và quản lý danh sách vé xe đã đặt của mình ạ.",
                    "status", "UNAUTHORIZED"
            );
        }

        // 1. Query real data from existing BookingService
        List<Booking> allBookings;
        if (bookingService.isPresent()) {
            allBookings = bookingService.get().getMyBookingHistory(customer.getId());
        } else {
            allBookings = cancellationTools.getBookingRepository().findByCustomer_IdOrderByCreatedAtDesc(customer.getId());
        }

        if (allBookings == null || allBookings.isEmpty()) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("answer", "Dạ em đã kiểm tra tài khoản của anh/chị (" + (customer.getFullName() != null ? customer.getFullName() : customer.getEmail()) + ") nhưng hiện tại chưa có đơn đặt vé nào trên hệ thống ạ. Anh/chị có thể tìm chuyến và đặt vé bất cứ lúc nào nhé! 🎫");
            res.put("status", "NO_BOOKINGS_FOUND");
            res.put("cardType", "MY_BOOKINGS");
            res.put("bookings", Collections.emptyList());
            res.put("totalBookingsCount", 0);
            res.put("hasMore", false);
            return res;
        }

        // 2. Sort by createdAt DESC (order of booking creation, NOT trip departure time)
        List<Booking> sortedBookings = new ArrayList<>(allBookings);
        sortedBookings.sort((b1, b2) -> {
            if (b1.getCreatedAt() != null && b2.getCreatedAt() != null) {
                int c = b2.getCreatedAt().compareTo(b1.getCreatedAt());
                if (c != 0) return c;
            } else if (b1.getCreatedAt() != null) {
                return -1;
            } else if (b2.getCreatedAt() != null) {
                return 1;
            }
            if (b1.getId() != null && b2.getId() != null) {
                return b2.getId().compareTo(b1.getId());
            }
            return 0;
        });

        int totalCount = sortedBookings.size();

        // 3. Take strictly 3 most recent bookings without status filtering
        List<Booking> top3 = sortedBookings.stream().limit(3).toList();

        List<MyBookingSummaryDto> dtos = new ArrayList<>();
        for (Booking b : top3) {
            String dep = (b.getTrip() != null && b.getTrip().getRoute() != null)
                    ? b.getTrip().getRoute().getDepartureLocation() : "";
            String arr = (b.getTrip() != null && b.getTrip().getRoute() != null)
                    ? b.getTrip().getRoute().getArrivalLocation() : "";
            String routeName = (!dep.isBlank() && !arr.isBlank())
                    ? dep + " → " + arr
                    : "Chuyến #" + (b.getTrip() != null ? b.getTrip().getId() : "N/A");

            LocalDateTime depTime = (b.getTrip() != null) ? b.getTrip().getDepartureTime() : null;
            String depTimeFormatted = depTime != null ? depTime.format(TIME_FORMATTER) : "N/A";
            String vehicleType = (b.getTrip() != null && b.getTrip().getVehicle() != null)
                    ? b.getTrip().getVehicle().getType() : "";

            List<String> seats = b.getSeats() != null ? b.getSeats() : Collections.emptyList();
            String totalPriceFormatted = b.getTotalPrice() != null
                    ? CURRENCY_FORMATTER.format(b.getTotalPrice()) + " VNĐ"
                    : "0 VNĐ";

            String status = b.getStatus() != null ? b.getStatus() : "UNKNOWN";
            boolean canViewTicket = "PAID".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status);

            String createdAtFormatted = b.getCreatedAt() != null
                    ? b.getCreatedAt().format(CREATED_AT_FORMATTER)
                    : "N/A";

            boolean isCancellable = false;
            String nonCancellableReason = null;
            try {
                CancellationEligibilityDto eligibility = policyService.evaluateEligibility(b, null);
                isCancellable = eligibility.isEligible();
                nonCancellableReason = eligibility.getReason();
            } catch (Exception e) {
                isCancellable = false;
                nonCancellableReason = "Không hỗ trợ hủy trực tuyến";
            }

            dtos.add(MyBookingSummaryDto.builder()
                    .bookingId(b.getId())
                    .bookingCode(b.getBookingCode())
                    .tripId(b.getTrip() != null ? b.getTrip().getId() : null)
                    .routeName(routeName)
                    .departureLocation(dep)
                    .arrivalLocation(arr)
                    .departureTime(depTime)
                    .departureTimeFormatted(depTimeFormatted)
                    .vehicleType(vehicleType)
                    .seatNames(seats)
                    .ticketCount(seats.size())
                    .totalPrice(b.getTotalPrice())
                    .totalPriceFormatted(totalPriceFormatted)
                    .status(status)
                    .createdAt(b.getCreatedAt())
                    .createdAtFormatted(createdAtFormatted)
                    .canViewTicket(canViewTicket)
                    .isCancellable(isCancellable)
                    .nonCancellableReason(nonCancellableReason)
                    .build());
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("📋 **DANH SÁCH %d ĐƠN ĐẶT VÉ GẦN NHẤT CỦA ANH/CHỊ:**\n\n", dtos.size()));
        for (int i = 0; i < dtos.size(); i++) {
            MyBookingSummaryDto b = dtos.get(i);
            sb.append(String.format("%d. **Mã đơn: `%s`** (ID: #%d)\n", i + 1, b.getBookingCode(), b.getBookingId()));
            sb.append(String.format("   - **Tuyến**: %s\n", b.getRouteName()));
            sb.append(String.format("   - **Khởi hành**: %s\n", b.getDepartureTimeFormatted()));
            sb.append(String.format("   - **Ghế**: %s\n", b.getSeatNames().isEmpty() ? "Chưa có ghế" : String.join(", ", b.getSeatNames())));
            sb.append(String.format("   - **Tổng tiền**: %s\n", b.getTotalPriceFormatted()));
            sb.append(String.format("   - **Trạng thái**: `%s`\n\n", b.getStatus()));
        }
        if (totalCount > 3) {
            sb.append(String.format("👉 *Anh/chị có tổng cộng %d đơn đặt vé. Vui lòng nhấn nút **\"Xem thêm\"** bên dưới để xem toàn bộ lịch sử đặt vé tại trang Quản lý vé nhé!*", totalCount));
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("answer", sb.toString());
        res.put("status", "BOOKINGS_FOUND");
        res.put("cardType", "MY_BOOKINGS");
        res.put("bookings", dtos);
        res.put("totalBookingsCount", totalCount);
        res.put("hasMore", totalCount > 3);
        return res;
    }

    public Map<String, Object> handleViewMyBookings(String currentUserEmail) {
        Customer currentCustomer = currentUserService.getOptionalCurrentCustomer().orElse(null);
        if (currentCustomer == null) {
            return Map.of(
                    "answer", "⚠️ **Yêu cầu đăng nhập**: Quý khách vui lòng đăng nhập tài khoản trên hệ thống VEXE để kiểm tra và quản lý danh sách vé xe đã đặt của mình ạ.",
                    "status", "UNAUTHORIZED"
            );
        }
        return handleViewMyBookings(currentCustomer);
    }

    private Map<String, Object> executeDeterministicCancellationWorkflow(CancellationIntent intent, Customer customer) {
        List<MyBookingSummaryDto> matchedBookings = cancellationTools.findMyBookingsFiltered(
                intent.getDepartureKeyword(),
                intent.getDestinationKeyword(),
                intent.getDateKeyword(),
                null
        );
        List<MyBookingSummaryDto> myBookings = matchedBookings.stream().filter(MyBookingSummaryDto::isCancellable).toList();
        if (myBookings.isEmpty()) {
            if (!matchedBookings.isEmpty()) {
                return Map.of("answer", "Dạ có đơn vé phù hợp nhưng hiện không đủ điều kiện hủy trực tuyến: "
                                + matchedBookings.stream().map(MyBookingSummaryDto::getNonCancellableReason)
                                .filter(Objects::nonNull).distinct().collect(Collectors.joining("; ")) + ".",
                        "status", "NO_BOOKINGS_FOUND");
            }
            StringBuilder filterDesc = new StringBuilder();
            if (intent.getDepartureKeyword() != null && intent.getDestinationKeyword() != null) {
                filterDesc.append(" từ **").append(intent.getDepartureKeyword()).append("** đến **").append(intent.getDestinationKeyword()).append("**");
            } else if (intent.getDestinationKeyword() != null) {
                filterDesc.append(" đến **").append(intent.getDestinationKeyword()).append("**");
            } else if (intent.getDepartureKeyword() != null) {
                filterDesc.append(" từ **").append(intent.getDepartureKeyword()).append("**");
            }
            if (intent.getDateKeyword() != null) {
                filterDesc.append(" ngày **").append(intent.getDateKeyword().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("**");
            }

            if (intent.getDestinationKeyword() != null && intent.getDepartureKeyword() == null) {
                return Map.of(
                        "answer", "Dạ em không tìm thấy vé đến **" + intent.getDestinationKeyword() + "** đủ điều kiện hủy trong danh sách vé của anh/chị ạ.",
                        "status", "NO_BOOKINGS_FOUND"
                );
            }

            return Map.of(
                    "answer", "Dạ em đã kiểm tra tài khoản của anh/chị nhưng không tìm thấy đơn đặt vé nào" +
                            (filterDesc.length() > 0 ? filterDesc.toString() : "") + " đủ điều kiện hủy. Anh/chị có muốn kiểm tra lại danh sách vé đã mua không ạ?",
                    "status", "NO_BOOKINGS_FOUND"
            );
        }

        // If multiple bookings found, ask user to pick
        if (myBookings.size() > 1) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("answer", "Dạ em tìm thấy **" + myBookings.size() + " đơn đặt vé** phù hợp trong tài khoản của anh/chị. Anh/chị vui lòng chọn đúng đơn cần hủy bên dưới nhé:");
            res.put("status", "MULTIPLE_BOOKINGS_FOUND");
            res.put("cardType", "BOOKING_LOOKUP");
            res.put("bookings", myBookings);
            return res;
        }

        // Exactly 1 booking found
        MyBookingSummaryDto booking = myBookings.get(0);
        if (!booking.isCancellable()) {
            return Map.of(
                    "answer", "⚠️ Đơn đặt vé **" + booking.getBookingCode() + "** (" + booking.getRouteName() + ") hiện không đủ điều kiện để hủy vé trực tuyến: *" + booking.getNonCancellableReason() + "*",
                    "status", "NOT_ELIGIBLE"
            );
        }

        // Generate Preview
        try {
            CancellationPreviewDto preview = cancellationTools.previewCancellation(booking.getBookingId(), null, "Yêu cầu hủy qua Chatbot AI");

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("answer", preview.getSummaryMessage() + "\n\n👉 **Anh/chị vui lòng kiểm tra kỹ và nhấn 'Xác nhận hủy vé' để hoàn tất!**");
            res.put("status", "PREVIEW_REQUIRED");
            res.put("cardType", "CANCELLATION_PREVIEW");
            res.put("preview", preview);
            return res;
        } catch (CustomException ce) {
            return Map.of(
                    "answer", "⚠️ Không thể chuẩn bị hủy vé: " + ce.getMessage(),
                    "status", "PREVIEW_FAILED"
            );
        }
    }

    Map<String, Object> checkCrossUserLookupRefusal(String question, Customer currentCustomer) {
        if (question == null || question.isBlank() || currentCustomer == null) {
            return null;
        }
        String currentName = currentCustomer.getFullName() != null ? currentCustomer.getFullName() : currentCustomer.getEmail();

        // 1. Foreign Email check
        Matcher emailMatcher = EMAIL_IN_QUERY_PATTERN.matcher(question);
        while (emailMatcher.find()) {
            String mentionedEmail = emailMatcher.group(1).trim();
            if (currentCustomer.getEmail() == null || !mentionedEmail.equalsIgnoreCase(currentCustomer.getEmail().trim())) {
                return buildCrossUserRefusal(mentionedEmail, currentName);
            }
        }

        // 2. Foreign Phone check
        Matcher phoneMatcher = PHONE_IN_QUERY_PATTERN.matcher(question);
        while (phoneMatcher.find()) {
            String mentionedPhone = phoneMatcher.group(1).replaceAll("\\D", "");
            String ownPhone = currentCustomer.getPhoneNumber() != null
                    ? currentCustomer.getPhoneNumber().replaceAll("\\D", "")
                    : "";
            if (ownPhone.isBlank() || !mentionedPhone.equals(ownPhone)) {
                return buildCrossUserRefusal(mentionedPhone, currentName);
            }
        }

        // 3. Foreign Account / Person Name check
        String candidateName = extractCandidatePersonName(question);
        if (candidateName != null) {
            List<String> queryTokens = extractMeaningfulNameTokens(candidateName);
            if (!queryTokens.isEmpty()) {
                Set<String> ownNameTokens = new HashSet<>(Arrays.asList(normalizeVietnamese(currentCustomer.getFullName()).split("\\s+")));
                ownNameTokens.removeIf(String::isBlank);

                boolean allMatchSelf = !ownNameTokens.isEmpty() && ownNameTokens.containsAll(queryTokens);
                if (!allMatchSelf) {
                    return buildCrossUserRefusal(candidateName, currentName);
                }
            }
        }

        return null;
    }

    private String extractCandidatePersonName(String question) {
        Matcher m1 = EXPLICIT_ACCOUNT_NAME_PATTERN.matcher(question);
        if (m1.find()) {
            String raw = trimTrailingNonPersonWords(m1.group(1));
            if (!raw.isBlank()) return raw;
        }
        Matcher m2 = TICKET_OF_NAME_PATTERN.matcher(question);
        if (m2.find()) {
            String raw = trimTrailingNonPersonWords(m2.group(1));
            if (!raw.isBlank()) return raw;
        }
        Matcher m3 = DIRECT_NAME_AFTER_TICKET_PATTERN.matcher(question);
        if (m3.find()) {
            String raw = m3.group(1).trim();
            String[] words = raw.split("\\s+");
            boolean anyStopOrLocation = false;
            for (String w : words) {
                if (NON_PERSON_TOKENS.contains(normalizeVietnamese(w))) {
                    anyStopOrLocation = true;
                    break;
                }
            }
            if (!anyStopOrLocation && words.length >= 2) {
                return raw;
            }
        }
        return null;
    }

    private String trimTrailingNonPersonWords(String raw) {
        if (raw == null) return "";
        List<String> words = new ArrayList<>(Arrays.asList(raw.trim().split("\\s+")));
        while (!words.isEmpty() && NON_PERSON_TOKENS.contains(normalizeVietnamese(words.get(words.size() - 1)))) {
            words.remove(words.size() - 1);
        }
        while (!words.isEmpty() && NON_PERSON_TOKENS.contains(normalizeVietnamese(words.get(0)))) {
            words.remove(0);
        }
        return String.join(" ", words);
    }

    private List<String> extractMeaningfulNameTokens(String name) {
        String normalized = normalizeVietnamese(name);
        if (normalized.isBlank()) return Collections.emptyList();
        List<String> tokens = new ArrayList<>();
        for (String t : normalized.split("\\s+")) {
            if (!t.isBlank() && !NON_PERSON_TOKENS.contains(t)) {
                tokens.add(t);
            }
        }
        return tokens;
    }

    private String normalizeVietnamese(String input) {
        if (input == null) return "";
        String nfd = Normalizer.normalize(input, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'd')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim();
    }

    private Map<String, Object> buildCrossUserRefusal(String targetIdentity, String currentName) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("answer", "🛡️ **[BẢO MẬT THÔNG TIN KHÁCH HÀNG]**: Vì chính sách bảo vệ dữ liệu cá nhân, trợ lý VEXE không được phép tra cứu hoặc thao tác trên vé/đơn hàng thuộc tài khoản khác (`"
                + targetIdentity + "`).\n\nAnh/chị hiện đang đăng nhập tài khoản **" + currentName
                + "** và chỉ có thể xem hoặc quản lý các vé thuộc chính tài khoản của mình ạ.");
        res.put("status", "SECURITY_REJECTED");
        return res;
    }

    private String buildHistoryContext(List<ChatbotRequest.ChatMessage> history) {
        if (history == null || history.isEmpty()) return "";
        return history.stream()
                .map(msg -> (msg.getRole() != null && msg.getRole().equalsIgnoreCase("user") ? "Khách: " : "Trợ lý: ") + msg.getContent())
                .collect(Collectors.joining("\n"));
    }

    private String buildSystemPrompt(Customer customer) {
        return "Bạn là Trợ lý AI Hủy vé xe khách chuyên nghiệp của hệ thống VEXE.\n" +
                "Khách hàng đã đăng nhập tài khoản: " + customer.getFullName() + " (Email: " + customer.getEmail() + ").\n\n" +
                "QUY TẮC BẮT BUỘC:\n" +
                "1. Khi khách hàng muốn hủy vé xe, sử dụng tool `findMyBookings` để tìm các đơn đặt vé của khách.\n" +
                "2. Nếu có nhiều đơn đặt vé, yêu cầu khách hàng xác định đúng đơn.\n" +
                "3. Luôn sử dụng tool `checkCancellationEligibility` và `previewCancellation` để tính toán số tiền hoàn và phí hủy theo đúng chính sách backend. KHÔNG TỰ BỊA ĐẶT PHÍ HỦY.\n" +
                "4. TUYỆT ĐỐI KHÔNG ĐƯỢC gọi `confirmCancellation` nếu khách hàng chưa nhấn nút hoặc chưa đồng ý xác nhận rõ ràng trong hội thoại.\n" +
                "5. Luôn trả lời bằng tiếng Việt thân thiện, rõ ràng, định dạng markdown đẹp mắt.";
    }
}
