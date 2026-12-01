# NHẬT KÝ SỬ DỤNG AI – ĐỒ ÁN MÔN HỌC
**Lập trình WWW (Java) – Mẫu dành cho sinh viên**

## 1. Thông tin nhóm

| Thông tin | Nội dung |
| :--- | :--- |
| **Tên đề tài** | VEXE – Website giới thiệu, bán vé xe trực tuyến (Tích hợp Vector AI & Tracking hành vi) |
| **Mã nhóm / Lớp** | Nhóm 01 – Đồ án môn Lập trình WWW (Java) – Khoa CNTT, ĐH Công nghiệp TP.HCM |
| **Giảng viên hướng dẫn** | Đặng Thị Thu Hà |
| **Link repository Git** | Backend: https://github.com/NghiaLuuu/Nhom01_WWW_Backend<br>Frontend: https://github.com/NghiaLuuu/Nhom01_WWW_Frontend |
| **Thành viên (MSSV – Họ tên – Vai trò)** | - `21058181` – **Lưu Trung Nghĩa** (Nhóm trưởng – Kiến trúc CSDL & hệ thống, Auth/OTP, RBAC, Vector AI, Chatbot, Tracking & Recommendation)<br>- `22659081` – **Nguyễn Minh Hoàng** (Core Business – Đặt vé, Giữ chỗ 5 phút, Thanh toán, Vé điện tử, Usecase)<br>- `21048321` – **Triệu Quốc An** (Quản lý Nhân viên & Khách hàng, Quy trình duyệt hủy vé, Thống kê doanh thu)<br>- `22653241` – **Võ Ngọc Thúy Vy** (Quản lý Xe, Tuyến xe, Chuyến xe, Sơ đồ Class Diagram)<br>*(Hỗ trợ thêm luồng tìm chuyến & sơ đồ ghế: Trần Bảo Xuyên)* |
| **Công cụ AI đã dùng** | ☑ ChatGPT &nbsp;&nbsp; ☐ Claude &nbsp;&nbsp; ☑ Gemini &nbsp;&nbsp; ☑ GitHub Copilot &nbsp;&nbsp; ☐ Cursor |

---

## 2. Lưu ý khi ghi nhật ký
- Ghi theo từng giai đoạn trong quá trình làm, đối chiếu trực tiếp với mã nguồn và lịch sử commit trên 2 repository.
- Không chỉ liệt kê prompt mà ghi rõ **AI sai ở đâu / nhóm đã kiểm tra và sửa như thế nào**.

---

## 3. Bảng nhật ký

| # | Ngày | Người dùng | Mục đích | Prompt chính | AI sai ở đâu / em đã sửa gì | File / commit |
| :-: | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 28/10 | `21058181` – Lưu Trung Nghĩa | Thiết kế entity JPA cho `Booking`, `Ticket`, `Trip`, `Seat` | *"Thiết kế các entity JPA cho đặt vé xe khách có `Trip`, `Booking`, `Ticket`, `Seat` dùng Lombok"* | AI mặc định để `@ManyToOne` là `FetchType.EAGER` và tạo quan hệ hai chiều không có `@JsonIgnore` gây lỗi N+1 và vòng lặp JSON khi trả API. Em sửa toàn bộ `@ManyToOne` sang `FetchType.LAZY` và bổ sung `@JsonIgnore` / `@JsonIgnoreProperties`. | `Booking.java`, `Ticket.java`, `Trip.java` |
| 2 | 04/11 | `21058181` – Lưu Trung Nghĩa | Cơ chế giữ ghế 5 phút chống bán trùng bằng Redis | *"Viết service giữ ghế trong 5 phút bằng Redis `setIfAbsent` khi nhiều khách đặt cùng lúc"* | Phiên bản đầu AI viết vòng lặp `setIfAbsent` từng ghế nhưng **không rollback** các ghế đã giữ trước đó nếu ghế sau bị trùng, gây kẹt ghế 5 phút. Em bổ sung `successfullyHeldKeys` và gọi `redisTemplate.delete(successfullyHeldKeys)` ngay khi có ghế thất bại. | `SeatHoldRedisServiceImpl.java` (`L54–L68`) |
| 3 | 11/11 | `21058181` – Lưu Trung Nghĩa | Tích hợp `pgvector` tìm chuyến xe tiếng Việt | *"Cấu hình Spring AI PgVectorStore trong PostgreSQL để tìm chuyến xe theo câu hỏi tiếng Việt"* | AI chỉ tìm theo vector similarity thuần khiến câu *"Sài Gòn đi Đà Lạt"* trả về cả chuyến chiều ngược *"Đà Lạt → TP.HCM"*. Em tự viết `VietnameseLocationNormalizer` chuẩn hóa địa danh + lọc cứng chiều đi/đến trong `PgVectorSearchService` và thêm `VectorCollectionGuard` kiểm tra đúng 1536 chiều. | `PgVectorSearchService.java`, `VectorCollectionGuard.java` |
| 4 | 15/11 | `21058181` – Lưu Trung Nghĩa | Chatbot đặt vé & tường lửa bảo mật prompt | *"Viết ChatbotService phân loại intent đặt vé, hủy vé, xem vé và hỏi đáp chuyến xe"* | AI gửi thẳng câu hỏi người dùng vào LLM/RAG nên dễ bị hỏi lộ mật khẩu, doanh thu nội bộ hoặc trả lời chuyến quá khứ. Em thêm `checkSecurityFirewall(userQuestion)` chạy đầu tiên ở `ChatbotService` và lọc `departureTime > now` + `isWebBookingOpen`. | `ChatbotService.java` (`L134–L180`) |
| 5 | 19/11 | `21058181` – Lưu Trung Nghĩa | Tracking hiện diện & tách hành trình A–Z | *"Viết API heartbeat đếm thời gian khách ở lại trang và gom sự kiện thành từng hành trình"* | AI chỉ tính tổng `end - start` nên sai số liệu khi khách mở tab bỏ đó. Em tách 2 bộ đếm `activeDurationSeconds` và `idleDurationSeconds`, phân 3 ngưỡng `ONLINE ≤ 120s`, `IDLE 120–300s`, `OFFLINE > 300s`, và tự cài 3 quy tắc ngắt hành trình A–Z. | `TrackingServiceImpl.java` (`L119–L148`, `L480–L500`) |
| 6 | 23/11 | `22659081` – Nguyễn Minh Hoàng & `21048321` – Triệu Quốc An | Quy trình hủy vé & hoàn tiền có duyệt | *"Xây dựng luồng khách gửi yêu cầu hủy vé và nhân viên duyệt hoàn tiền"* | AI ban đầu cho phép hủy thẳng booking mà không kiểm tra thời gian trước giờ xe chạy, không tách trạng thái `CANCEL_REQUESTED` và không trả ghế về danh sách ghế trống. Nhóm sửa lại bổ sung `CancelRequest` duyệt 2 bước, `CancellationFinancialRecord` và loại vé `CANCELLED` khỏi `findBookedSeatIdsByTripId`. | `CancelRequestServiceImpl.java`, `TicketRepository.java` |
| 7 | 26/11 | `21058181` – Lưu Trung Nghĩa | Tách phân quyền chi tiết 27 quyền CRUD × 8 phân hệ | *"Thiết kế ma trận phân quyền nhân viên theo từng module trong hệ thống"* | AI sinh mỗi module 1 quyền gộp (`TRIP_MANAGE`, `REPORT_MANAGE`), không thể cấp quyền "chỉ Xem báo cáo, không được Xuất file". Nhóm tách thành **27 quyền CRUD**, gắn `@PreAuthorize` trên từng API, mở rộng modal ma trận trên FE và thu hồi JWT cũ khi đổi quyền. | `RoleServiceImpl.java`, `UserManagement.tsx` (`0f3c62b`, `b9b80e4`) |
| 8 | 28/11 | `21058181` – Lưu Trung Nghĩa | Rà soát từ ngữ & dữ liệu cứng giao diện Admin | *"Kiểm tra toàn bộ giao diện Admin xem có dữ liệu giả hay từ ngữ không phù hợp không"* | AI sinh trước đó chèn số liệu mock cứng trên Dashboard/Route/Vehicle và dùng từ ngữ không đúng ngữ cảnh nhà xe ("Trung tâm chỉ huy", "Cán bộ"). Nhóm audit 13 file FE, thay bằng API thật và chuẩn hóa từ ngữ. | 13 file Admin FE (`c5edf42`) |
| 9 | 30/11 | Trần Bảo Xuyên & Lưu Trung Nghĩa | Sơ đồ ghế 2 tầng (`SeatMap`) & `TripServiceImpl` | *"Triển khai createTrip/updateTrip, API seat-availability và SeatMap 2 tầng cho Limousine/Giường nằm"* | Code AI tạo `SeatMap.tsx` thiếu điều kiện chia 5 cột cho hàng ghế băng cuối của `SLEEPER_40`, làm ghế `A17` và `B17` bị bóp hẹp vào cột lối đi; đồng thời `resolveBusType` nhận nhầm Limousine 22–24 chỗ thành `LIMOUSINE_34`. Nhóm phát hiện khi test trình duyệt thật và sửa ngay trên `main`. | `SeatMap.tsx`, `seatMap.ts` (`47d800a`, `a274d9d`) |
| 10 | 01/12 | `21058181` – Lưu Trung Nghĩa | Swagger OpenAPI, Postman, MockMvc & Fix `docker-compose` | *"Bổ sung Swagger OpenAPI, Postman collection, Controller test và kiểm tra chạy thử từ repo mới"* | `docker-compose.yml` dùng volume `external: true` và `application.example.yml` thiếu giá trị mặc định cho `OPENAI_API_KEY` sẽ gây lỗi khi clone về máy mới; `UserServiceImpl` còn 10 hàm stub `return null`. Nhóm sửa `docker-compose.yml`, `application.example.yml`, xóa mã chết, thêm `springdoc-openapi` 3.0.0, Postman và 3 bộ `MockMvc` Controller test. | `pom.xml`, `OpenApiConfig.java`, `TripControllerTest.java` (`4fb4534`, `a17d921`) |

---

## 4. Tổng hợp mức độ sử dụng AI

| Phần việc | Tự làm (%) | Có AI hỗ trợ (%) | Ghi chú |
| :--- | :---: | :---: | :--- |
| Thiết kế CSDL / entity | 55% | 45% | Nhóm tự thiết kế lược đồ, kiểm tra `LAZY`, khóa ngoại và quan hệ `pgvector`. |
| Repository / Service | 45% | 55% | AI gợi ý khung code; nhóm tự sửa logic Redis Lock, lọc chiều tuyến, 3 quy tắc Tracking, công thức Recommendation. |
| Controller / REST API | 50% | 50% | Nhóm kiểm tra mã HTTP (`400/401/403/404/409`), `GlobalExceptionHandler` và contract FE/BE. |
| Bảo mật (Spring Security) | 60% | 40% | Nhóm tự tách 27 quyền CRUD, thu hồi JWT khi đổi quyền và xây dựng Security Firewall cho Chatbot. |
| Kiểm thử | 55% | 45% | Nhóm tự viết kịch bản `verify-system.mjs` (95/95) và test trình duyệt thật phát hiện lỗi `SeatMap`. |
| Giao diện / tài liệu | 45% | 55% | Nhóm rà soát từ ngữ, thay dữ liệu giả bằng API thật, tạo bộ slide HTML/CSS và tài liệu hướng dẫn. |

---

## 5. Báo cáo tự đánh giá

**1. AI đã giúp nhóm hiệu quả nhất ở việc gì? Vì sao?**  
AI giúp nhóm tăng tốc rõ rệt ở các phần có cấu trúc lặp lại hoặc cần dựng khung nhanh: tạo DTO, Repository query, khung cấu hình Spring Security JWT, mẫu component React + Tailwind CSS và sinh bộ unit test khởi đầu với Mockito/MockMvc. Nhờ giảm thời gian viết mã mẫu, nhóm có thêm thời gian tập trung vào các bài toán nghiệp vụ trọng tâm như giữ ghế Redis chống bán trùng, tích hợp `pgvector` trong PostgreSQL, theo dõi hành vi khách hàng và phân quyền chi tiết 27 thao tác CRUD.

**2. Ở đâu AI không giúp được hoặc làm sai? Nhóm phát hiện bằng cách nào (đọc mã, test, chạy thử, tài liệu)?**  
AI thường sai ở những chỗ gắn với ngữ cảnh thực tế của hệ thống hoặc ràng buộc đa tầng:
- **Sai logic đồng thời (đọc mã & test):** Ở `SeatHoldRedisServiceImpl`, AI giữ từng ghế nhưng không hoàn tác khi ghế sau bị trùng.
- **Sai nghiệp vụ tìm kiếm tiếng Việt (chạy thử thực tế):** Tìm vector thuần trả nhầm chiều ngược *"Đà Lạt → TP.HCM"* khi hỏi *"Sài Gòn đi Đà Lạt"*, và Chatbot trả luôn chuyến quá khứ nếu không lọc thêm điều kiện thời gian.
- **Sai giao diện với dữ liệu thật (test trình duyệt):** `SeatMap.tsx` biên dịch TypeScript bình thường nhưng khi mở trên trình duyệt với xe 34 chỗ thật thì ghế `A17`/`B17` bị bóp hẹp vào khe lối đi.
- **Để lại mã thừa / dữ liệu giả (audit mã nguồn):** `UserServiceImpl` còn hàm stub `return null`, các trang Admin ban đầu còn số liệu mock cứng và `docker-compose.yml` dùng `external: true` gây lỗi khi chạy trên máy khác.

**3. Kiến thức nào em thật sự hiểu thêm nhờ quá trình kiểm tra và sửa mã do AI sinh ra?**  
Quá trình đọc, debug và sửa lỗi AI giúp nhóm nắm vững:
- Vì sao cần `FetchType.LAZY` kết hợp `@Transactional` ở tầng Service để tránh N+1 và `LazyInitializationException`, đồng thời tách DTO thay vì trả trực tiếp Entity.
- Cơ chế nguyên tử của Redis `setIfAbsent` và cách thiết kế rollback thủ công ở tầng cache khi đặt nhiều ghế.
- Ý nghĩa và cách xử lý tập trung từng mã trạng thái HTTP (`400`, `401`, `403`, `404`, `409`) thông qua `@ControllerAdvice` (`GlobalExceptionHandler`) và `AuthenticationEntryPoint`.
- Cách kiểm thử tầng Controller bằng `MockMvc` kết hợp `@ControllerAdvice` và kiểm tra độ khớp giao diện thực tế bằng trình duyệt.

**4. Nếu làm lại đồ án, em sẽ dùng AI khác đi như thế nào?**  
Nếu làm lại từ đầu, nhóm sẽ: (1) chốt rõ lược đồ CSDL và hợp đồng API (DTO + mã lỗi HTTP) trước khi sinh code từng tầng để không phải dọn stub thừa; (2) yêu cầu AI viết kèm unit test cho cả trường hợp biên và lỗi ngay tại thời điểm tạo chức năng; (3) chạy thử trên trình duyệt/Docker ngay sau mỗi module và ghi nhật ký AI song song với từng commit Git để giữ tiến độ đều đặn giữa các thành viên.

---

## 6. Cam kết
Chúng em cam kết nội dung nhật ký trên là trung thực, phản ánh đúng việc sử dụng AI trong đồ án, và mỗi thành viên có thể giải thích, chỉnh sửa phần mã mình phụ trách khi được yêu cầu.

| Thành viên 1 | Thành viên 2 | Thành viên 3 | Thành viên 4 |
| :---: | :---: | :---: | :---: |
| *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* |
| **Lưu Trung Nghĩa** | **Nguyễn Minh Hoàng** | **Triệu Quốc An** | **Võ Ngọc Thúy Vy** |
