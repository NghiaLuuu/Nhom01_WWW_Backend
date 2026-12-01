# NHẬT KÝ SỬ DỤNG AI – ĐỒ ÁN MÔN HỌC
**Lập trình WWW (Java) – Nhóm 01**

---

## 1. Thông tin nhóm

| Thông tin | Nội dung |
| :--- | :--- |
| **Tên đề tài** | Hệ thống Đặt Vé Xe Khách Trực Tuyến Thông Minh (VEXE) |
| **Mã nhóm / Lớp** | Nhóm 01 — Lập trình WWW (Java) — Khoa CNTT, ĐH Công nghiệp TP.HCM |
| **Link repository Git** | Backend: `https://github.com/NghiaLuuu/Nhom01_WWW_Backend`<br>Frontend: `https://github.com/NghiaLuuu/Nhom01_WWW_Frontend` |
| **Thành viên (MSSV – Họ tên – Vai trò)** | 1. `21058181` – Lưu Trung Nghĩa (`NghiaLuuu`) – Trưởng nhóm, Kiến trúc BE/FE, Vector AI, Tracking, RBAC, Báo cáo<br>2. `minhhoanghtm` – Thành viên – Nghiệp vụ Booking, Hủy vé, Lịch sử & Giao diện khách hàng<br>3. `antrieu191` – Thành viên – Quản lý Tuyến đường, Xe & Kiểm thử<br>4. `tbxcm2003` – Thành viên – Sơ đồ ghế 2 tầng (`SeatMap`), `TripServiceImpl`, `seat-availability`<br>5. `MeiV34` – Thành viên – Giao diện công khai & Hỗ trợ kiểm thử |
| **Công cụ AI đã dùng** | [x] ChatGPT &nbsp; [ ] Claude &nbsp; [x] Gemini &nbsp; [x] GitHub Copilot &nbsp; [ ] Cursor |

---

## 2. Lưu ý khi đối chiếu với mã nguồn
- Toàn bộ các mục dưới đây được ghi theo tiến độ từng giai đoạn phát triển, đối chiếu trực tiếp với file và lịch sử commit trên 2 repository.
- Nhóm giữ nguyên lịch sử commit trên nhánh `main` (không squash) để giảng viên đối chiếu.

---

## 3. Bảng nhật ký sử dụng AI

| # | Ngày | Người dùng | Mục đích | Prompt chính | AI sai ở đâu / em đã sửa gì | File / commit |
| :-: | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 28/10 | Nghĩa | Thiết kế entity JPA cho `Booking`, `Ticket`, `Trip`, `Seat` | *"Thiết kế các entity JPA cho đặt vé xe khách có `Trip`, `Booking`, `Ticket`, `Seat` dùng Lombok"* | AI mặc định để `@ManyToOne` là `FetchType.EAGER` và tạo quan hệ hai chiều không có `@JsonIgnore` gây lỗi N+1 và vòng lặp JSON khi trả API. Em sửa toàn bộ `@ManyToOne` sang `FetchType.LAZY` và bổ sung `@JsonIgnore` / `@JsonIgnoreProperties` ở phía tham chiếu ngược. | `Booking.java`, `Ticket.java`, `Trip.java` |
| 2 | 04/11 | Nghĩa | Cơ chế giữ ghế chống bán trùng bằng Redis | *"Viết service giữ ghế trong 5 phút bằng Redis `setIfAbsent` khi nhiều khách đặt cùng lúc"* | Phiên bản đầu AI viết vòng lặp `setIfAbsent` từng ghế nhưng **không rollback** các ghế đã giữ trước đó nếu ghế thứ 2 bị trùng, gây kẹt ghế của khách trong 5 phút. Em bổ sung danh sách `successfullyHeldKeys` và tự động `redisTemplate.delete(successfullyHeldKeys)` ngay khi phát hiện `failedSeatNames` khác rỗng. | `SeatHoldRedisServiceImpl.java` (`L54–L68`) |
| 3 | 11/11 | Nghĩa | Tích hợp `pgvector` tìm chuyến xe tiếng Việt | *"Cấu hình Spring AI PgVectorStore trong PostgreSQL để tìm chuyến xe theo câu hỏi tiếng Việt"* | AI chỉ tìm theo vector similarity thuần, dẫn đến câu *"Sài Gòn đi Đà Lạt"* trả về cả chuyến chiều ngược *"Đà Lạt → TP.HCM"*, và bảng vector có nguy cơ lệch dimension nếu đổi model. Em tự viết `VietnameseLocationNormalizer` chuẩn hóa địa danh + lọc cứng `departureLocationNormalized` / `arrivalLocationNormalized` trong `PgVectorSearchService` và tạo `VectorCollectionGuard` kiểm tra `1536` chiều trước khi đọc/ghi. | `PgVectorSearchService.java`, `VectorCollectionGuard.java` |
| 4 | 15/11 | Nghĩa | Xây dựng Chatbot đặt vé & bảo mật prompt | *"Viết ChatbotService phân loại intent đặt vé, hủy vé, xem vé và hỏi đáp chuyến xe"* | AI gửi thẳng câu hỏi người dùng vào LLM/RAG nên dễ bị hỏi lộ thông tin tài khoản, doanh thu nội bộ hoặc trả lời các chuyến đã chạy trong quá khứ. Em thêm lớp `checkSecurityFirewall(userQuestion)` chạy đầu tiên ở `ChatbotService.java` để chặn prompt nhạy cảm, đồng thời lọc `departureTime > now` và `isWebBookingOpen`. | `ChatbotService.java` (`L134–L180`) |
| 5 | 19/11 | Nghĩa | Hệ thống Tracking hiện diện & tách hành trình A–Z | *"Viết API heartbeat đếm thời gian khách ở lại trang và gom sự kiện thành từng hành trình"* | AI chỉ cộng dồn tổng thời gian từ lúc mở tab đến lúc đóng (`end - start`), làm sai số liệu khi khách mở tab bỏ đó. Em sửa mô hình thành tách 2 bộ đếm `activeDurationSeconds` và `idleDurationSeconds`, phân 3 ngưỡng `ONLINE ≤ 120s`, `IDLE 120–300s`, `OFFLINE > 300s`, và tự viết 3 quy tắc ngắt hành trình A–Z (chốt đơn, > 45p, đổi tuyến > 20p). | `TrackingServiceImpl.java` (`L119–L148`, `L480–L500`) |
| 6 | 23/11 | minhhoanghtm | Quy trình hủy vé & hoàn tiền có duyệt | *"Xây dựng luồng khách gửi yêu cầu hủy vé và nhân viên duyệt hoàn tiền"* | AI ban đầu cho phép hủy thẳng booking mà không kiểm tra thời gian trước giờ xe chạy, không tách trạng thái `CANCEL_REQUESTED` và không hoàn trả ghế cho `findBookedSeatIdsByTripId`. Nhóm sửa lại bổ sung `CancelRequest` duyệt 2 bước, `CancellationFinancialRecord` tách tiền thật/demo và loại vé `CANCELLED` khỏi truy vấn ghế đã đặt. | `CancelRequestServiceImpl.java`, `TicketRepository.java` |
| 7 | 26/11 | Nghĩa | Tách phân quyền chi tiết 27 quyền CRUD | *"Thiết kế ma trận phân quyền nhân viên theo từng module trong hệ thống"* | AI sinh mỗi module 1 quyền gộp (`TRIP_MANAGE`, `REPORT_MANAGE`), khiến Admin không thể cấp quyền "chỉ Xem báo cáo, không được Xuất file". Nhóm tách thành **27 quyền CRUD × 8 phân hệ**, cập nhật `@PreAuthorize` trên từng API Backend, mở rộng modal ma trận trên Frontend và thu hồi JWT cũ khi đổi quyền. | `RoleServiceImpl.java`, `UserManagement.tsx` (`0f3c62b`, `b9b80e4`) |
| 8 | 28/11 | Nghĩa | Rà soát từ ngữ & dữ liệu cứng ở giao diện Admin | *"Kiểm tra toàn bộ giao diện Admin xem có dữ liệu giả hay từ ngữ không phù hợp không"* | AI sinh trước đó chứa số liệu thống kê mock cứng trên Dashboard/Route/Vehicle và dùng từ ngữ mang tính quân sự ("Trung tâm chỉ huy", "Cán bộ"). Nhóm audit 13 file Frontend, thay toàn bộ thống kê cứng bằng API thật và chuẩn hóa từ ngữ đúng nghiệp vụ nhà xe. | 13 file Admin FE (`c5edf42`) |
| 9 | 30/11 | tbxcm2003 & Nghĩa | Hoàn thiện `TripServiceImpl` & Sơ đồ ghế 2 tầng | *"Triển khai createTrip/updateTrip, API seat-availability và SeatMap 2 tầng cho Limousine/Giường nằm"* | Code AI tạo `SeatMap.tsx` bị thiếu điều kiện chia 5 cột cho hàng ghế băng cuối của `SLEEPER_40`, làm ghế `A17` và `B17` bị bóp hẹp vào khe lối đi; đồng thời `resolveBusType` nhận nhầm xe Limousine 22–24 chỗ thành `LIMOUSINE_34`. Nhóm phát hiện qua test trực quan trình duyệt và sửa ngay trên `main`. | `SeatMap.tsx`, `seatMap.ts` (`47d800a`, `a274d9d`) |
| 10 | 01/12 | Nghĩa | Bổ sung Swagger, Postman, Controller Test & Fix `docker-compose` | *"Kiểm tra đồ án theo rubric chấm điểm, thêm Swagger OpenAPI, Postman và MockMvc test"* | `docker-compose.yml` ban đầu dùng volume `external: true` nên máy mới clone về không chạy được, và `UserServiceImpl` còn 10 hàm stub `return null` từ giai đoạn đầu. Nhóm đã sửa `docker-compose.yml`, xóa mã chết, thêm `springdoc-openapi` 3.0.0, Postman collection và Controller test `MockMvc`. | `pom.xml`, `OpenApiConfig.java`, `TripControllerTest.java` |

---

## 4. Tổng hợp mức độ sử dụng AI

| Phần việc | Tự làm (%) | Có AI hỗ trợ (%) | Ghi chú |
| :--- | :---: | :---: | :--- |
| Thiết kế CSDL / Entity | 55% | 45% | Nhóm tự thiết kế lược đồ, kiểm tra `LAZY`, khóa ngoại và quan hệ `pgvector`. |
| Repository / Service | 45% | 55% | AI gợi ý khung code; nhóm tự viết và sửa logic Redis Lock, lọc chiều tuyến, 3 quy tắc Tracking, công thức Hybrid Recommendation. |
| Controller / REST API | 50% | 50% | Nhóm kiểm tra mã HTTP (`400/401/403/404/409`), `GlobalExceptionHandler` và contract với Frontend. |
| Bảo mật (Spring Security & RBAC) | 60% | 40% | Nhóm tự tách 27 quyền CRUD, thu hồi JWT khi đổi quyền và cấu hình Security Firewall cho Chatbot. |
| Kiểm thử (Unit, Controller, E2E) | 55% | 45% | Nhóm tự viết kịch bản `verify-system.mjs` (95/95) và kiểm thử trình duyệt phát hiện lỗi `SeatMap`. |
| Giao diện / Tài liệu / Slide | 45% | 55% | Nhóm chỉnh sửa từ ngữ nghiệp vụ, thay dữ liệu mock bằng API thật và kiểm tra trực quan từng màn hình. |

---

## 5. Báo cáo tự đánh giá

### 1. AI đã giúp nhóm hiệu quả nhất ở việc gì? Vì sao?
AI giúp nhóm tăng tốc rõ rệt ở các phần có cấu trúc lặp lại hoặc cần dựng khung nhanh: tạo DTO, Repository query, khung cấu hình Spring Security JWT, mẫu component React + Tailwind CSS, và sinh bộ unit test khởi đầu với Mockito/MockMvc. Nhờ không mất nhiều thời gian cho code mẫu (boilerplate), nhóm có thêm thời gian tập trung vào các bài toán nghiệp vụ khó như giữ ghế Redis chống xung đột, tích hợp `pgvector` trong PostgreSQL, theo dõi hành vi khách hàng và phân quyền chi tiết 27 thao tác CRUD.

### 2. Ở đâu AI không giúp được hoặc làm sai? Nhóm phát hiện bằng cách nào?
AI thường sai ở những chỗ gắn với **ngữ cảnh thực tế của hệ thống** hoặc **ràng buộc đa tầng**:
- **Sai logic đồng thời & dữ liệu:** Ở `SeatHoldRedisServiceImpl`, AI chỉ giữ từng ghế mà không hoàn tác khi ghế sau bị trùng; nhóm phát hiện khi đọc kỹ code và viết test đặt nhiều ghế song song.
- **Sai nghiệp vụ tiếng Việt & RAG:** Tìm kiếm vector thuần trả nhầm chiều đi/về khi khách gõ *"Sài Gòn đi Đà Lạt"*; nhóm phát hiện khi chạy thử câu hỏi thật trên Postman/UI.
- **Sai giao diện theo dữ liệu thật:** Ở `SeatMap.tsx`, nhìn code TypeScript vẫn build bình thường (`tsc` không báo lỗi), nhưng khi nhóm chạy trình duyệt thật với dữ liệu xe 34 chỗ trong PostgreSQL mới phát hiện `A17`/`B17` bị bóp nhỏ vào cột lối đi.
- **Sinh mã thừa / mock cứng:** AI để lại hàm stub `return null` trong `UserServiceImpl` và chèn số liệu mock cứng ở trang Admin; nhóm phát hiện khi audit toàn bộ codebase trước khi nộp.

### 3. Kiến thức nào em thật sự hiểu thêm nhờ quá trình kiểm tra và sửa mã do AI sinh ra?
Quá trình đọc, debug và sửa lỗi AI giúp nhóm nắm chắc bản chất thay vì chỉ gọi thư viện:
- Hiểu rõ vì sao `FetchType.LAZY` kết hợp `@Transactional` giải quyết được N+1 và tránh lỗi `LazyInitializationException` / vòng lặp JSON.
- Hiểu cơ chế nguyên tử của Redis `setIfAbsent` và lý do phải thiết kế rollback thủ công ở tầng cache.
- Phân biệt rõ vai trò của từng mã HTTP (`400` validation, `401` chưa đăng nhập/hết hạn JWT, `403` thiếu quyền `@PreAuthorize`, `404` không tìm thấy, `409` xung đột giữ ghế/trùng dữ liệu) và cách xử lý tập trung bằng `@ControllerAdvice`.
- Nắm vững cách cấu hình `SecurityFilterChain` stateless với JWT Filter và kiểm thử Controller bằng `MockMvc`.

### 4. Nếu làm lại đồ án, em sẽ dùng AI khác đi như thế nào?
Nếu làm lại từ đầu, nhóm sẽ:
1. Chốt rõ **API contract (DTO request/response + mã lỗi HTTP)** và **lược đồ CSDL** trước khi nhờ AI sinh code từng tầng, tránh việc lúc đầu Controller trả trực tiếp Entity còn các service cũ để lại stub thừa.
2. Yêu cầu AI viết **kèm unit test cho cả trường hợp biên và lỗi** ngay tại thời điểm tạo chức năng, thay vì để đến cuối kỳ mới rà soát bổ sung.
3. Sau mỗi tính năng AI hỗ trợ, chạy kiểm tra thực tế ngay với dữ liệu thật trên trình duyệt và ghi nhật ký AI song song với từng commit Git để không bị dồn việc vào cuối đợt.

---

## 6. Cam kết
Chúng em cam kết nội dung nhật ký trên là trung thực, phản ánh đúng việc sử dụng AI trong đồ án, và mỗi thành viên có thể giải thích, chỉnh sửa phần mã mình phụ trách khi được yêu cầu.

| Thành viên 1 | Thành viên 2 | Thành viên 3 |
| :---: | :---: | :---: |
| *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* |
| **Lưu Trung Nghĩa** | | |
