# NHẬT KÝ SỬ DỤNG AI – ĐỒ ÁN MÔN HỌC
**Lập trình WWW (Java) – Mẫu dành cho sinh viên**

## 1. Thông tin nhóm

| Thông tin | Nội dung |
| :--- | :--- |
| **Tên đề tài** | VEXE – Website giới thiệu, bán vé xe trực tuyến (Tích hợp Vector AI & Tracking hành vi) |
| **Mã nhóm / Lớp** | Nhóm 01 – Đồ án môn Lập trình WWW (Java) – Khoa CNTT, ĐH Công nghiệp TP.HCM |
| **Giảng viên hướng dẫn** | Đặng Thị Thu Hà |
| **Link repository Git** | Backend: https://github.com/NghiaLuuu/Nhom01_WWW_Backend<br>Frontend: https://github.com/NghiaLuuu/Nhom01_WWW_Frontend |
| **Thành viên (MSSV – Họ tên – Vai trò)** | 1. `21058181` – **Lưu Trung Nghĩa** (Nhóm trưởng – Kiến trúc CSDL & hệ thống, Auth/OTP, RBAC, Vector AI, Chatbot, Tracking & Recommendation)<br>2. `22659081` – **Nguyễn Minh Hoàng** (Core Business – Đặt vé, Giữ chỗ 5 phút, Thanh toán, Vé điện tử, Usecase)<br>3. `(Điền MSSV)` – **Trần Bảo Xuyên** (Tra cứu chuyến, Sơ đồ ghế 2 tầng `SeatMap`, `TripService`, Trang giới thiệu)<br>4. `22653241` – **Võ Ngọc Thúy Vy** (Quản lý Xe, Tuyến xe, Chuyến xe, Sơ đồ Class Diagram)<br>5. `21048321` – **Triệu Quốc An** (Quản lý Nhân viên & Khách hàng, Quy trình duyệt hủy vé, Thống kê doanh thu) |
| **Công cụ AI đã dùng** | ☑ ChatGPT &nbsp;&nbsp; ☐ Claude &nbsp;&nbsp; ☑ Gemini &nbsp;&nbsp; ☑ GitHub Copilot &nbsp;&nbsp; ☐ Cursor |

---

## 2. Lưu ý khi ghi nhật ký
- Ghi theo từng giai đoạn trong quá trình làm, đối chiếu trực tiếp với mã nguồn và lịch sử commit trên 2 repository.
- Không chỉ liệt kê prompt mà ghi rõ **AI sai ở đâu / nhóm đã kiểm tra và sửa như thế nào**.

---

## 3. Bảng nhật ký

| # | Ngày | Người dùng | Mục đích | Prompt chính | AI sai ở đâu / nhóm đã sửa gì | File / commit |
| :-: | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 09/08/2026 | `21058181` – Lưu Trung Nghĩa | Khởi tạo kiến trúc & Entity JPA `Booking`, `Ticket`, `Trip`, `Seat` | *"Thiết kế các entity JPA cho đặt vé xe khách có `Trip`, `Booking`, `Ticket`, `Seat` dùng Lombok"* | AI mặc định để `@ManyToOne` là `FetchType.EAGER` và tạo quan hệ hai chiều không có `@JsonIgnore` gây lỗi N+1 và vòng lặp JSON. Nhóm sửa sang `FetchType.LAZY` và bổ sung `@JsonIgnore`. | `Booking.java`, `Ticket.java` – `4c4aee1` |
| 2 | 13/08/2026 | `21058181` – Lưu Trung Nghĩa & `22659081` – Nguyễn Minh Hoàng | Cơ chế giữ ghế 5 phút & luồng vé điện tử | *"Viết service giữ ghế trong 5 phút bằng Redis `setIfAbsent` khi nhiều khách đặt cùng lúc"* | Phiên bản đầu AI lặp `setIfAbsent` từng ghế nhưng **không rollback** các ghế đã giữ trước đó nếu ghế sau bị trùng, gây kẹt ghế 5 phút. Nhóm thêm `successfullyHeldKeys` và gọi `redisTemplate.delete(...)` ngay khi trùng. | `SeatHoldRedisServiceImpl.java` – `f675ae5` |
| 3 | 19/08/2026 | `21058181` – Lưu Trung Nghĩa & `22653241` – Võ Ngọc Thúy Vy | AuditLog, `GlobalExceptionHandler` & Quản lý Tuyến/Xe | *"Viết Hibernate Listener ghi AuditLog, Refresh Token và CRUD Route/Vehicle"* | AI ghi AuditLog cả mật khẩu raw và không có `tokenVersion` để thu hồi JWT cũ. Nhóm thêm mask dữ liệu nhạy cảm, bổ sung `tokenVersion` và `@ControllerAdvice` chuẩn hóa mã HTTP. | `GlobalExceptionHandler.java` – `ac77d8d`, `982647b` |
| 4 | 27–29/10/2026 | `22659081` – Nguyễn Minh Hoàng & `21058181` – Lưu Trung Nghĩa | Tích hợp `pgvector` tìm chuyến xe tiếng Việt & Chatbot RAG | *"Cấu hình Spring AI PgVectorStore trong PostgreSQL để tìm chuyến xe theo tiếng Việt"* | AI chỉ tìm vector similarity thuần khiến *"Sài Gòn đi Đà Lạt"* trả về cả chiều ngược. Nhóm tự viết `VietnameseLocationNormalizer` + lọc cứng chiều đi/đến và thêm `VectorCollectionGuard` kiểm tra 1536 chiều. | `PgVectorSearchService.java` – `aff9187`, `c7263f2` |
| 5 | 30/10/2026 | `21058181` – Lưu Trung Nghĩa & `22653241` – Võ Ngọc Thúy Vy | Tracking hiện diện & gộp phiên vãng lai thành hành trình A–Z | *"Viết API heartbeat đếm thời gian ở lại trang và gom sự kiện thành từng hành trình"* | AI chỉ tính tổng `end - start` làm sai số khi khách treo tab. Nhóm tách 2 bộ đếm `activeDurationSeconds` / `idleDurationSeconds`, phân 3 ngưỡng `ONLINE/IDLE/OFFLINE` và tự cài 3 quy tắc ngắt hành trình A–Z. | `TrackingServiceImpl.java` – `cad7b38`, `67cccb4` |
| 6 | 02/11/2026 | `22659081` – Nguyễn Minh Hoàng & `21058181` – Lưu Trung Nghĩa | Chặn chuyến quá khứ & tường lửa bảo mật Chatbot | *"Lọc chuyến xe tương lai trong RAG và chặn câu hỏi nhạy cảm ở Chatbot"* | AI trả về cả chuyến đã chạy trong quá khứ và gửi thẳng prompt nhạy cảm (hỏi mật khẩu, doanh thu) vào LLM. Nhóm thêm `checkSecurityFirewall()` chạy đầu tiên và lọc chặt `departureTime > now`. | `ChatbotService.java` – `e85921e`, `0153f47` |
| 7 | 27–29/11/2026 | `22659081` – Nguyễn Minh Hoàng & `21048321` – Triệu Quốc An | Quy trình duyệt hủy vé & Báo cáo doanh thu tách thu thật/demo | *"Hoàn thiện luồng duyệt hủy vé CancelRequest và thống kê doanh thu Admin"* | AI ban đầu gộp chung tiền thu thật và hoàn tiền mô phỏng, chưa trả ghế về danh sách trống khi hủy. Nhóm tách `CancellationFinancialRecord` và loại vé `CANCELLED` khỏi `findBookedSeatIdsByTripId`. | `CancelRequestServiceImpl.java` – `291d259`, `20bcaa3` |
| 8 | 29/11/2026 | `21058181` – Lưu Trung Nghĩa | Tách 27 quyền CRUD × 8 phân hệ & xóa mock Admin FE | *"Tách phân quyền chi tiết từng thao tác CRUD và kiểm tra dữ liệu giả giao diện Admin"* | AI sinh mỗi module 1 quyền gộp nên không tách được Xem vs Xuất báo cáo, đồng thời chèn số liệu mock cứng ở Admin. Nhóm tách 27 quyền CRUD, thu hồi JWT cũ và thay API thật cho 13 file FE. | `RoleServiceImpl.java` – `0f3c62b`, `c5edf42` |
| 9 | 01/12/2026 | Trần Bảo Xuyên & `21058181` – Lưu Trung Nghĩa | `TripServiceImpl`, API `seat-availability` & `SeatMap` 2 tầng | *"Triển khai createTrip/updateTrip, seat-availability và SeatMap 2 tầng"* | Code AI tạo `SeatMap.tsx` thiếu điều kiện chia 5 cột cho `SLEEPER_40` làm ghế `A17`/`B17` bị bóp vào lối đi; `resolveBusType` nhận nhầm Limousine 24 thành 34. Nhóm test trình duyệt phát hiện và sửa trên `main`. | `SeatMap.tsx`, `TripServiceImpl.java` – `47d800a`, `a274d9d` |
| 10 | 01/12/2026 | Cả nhóm (Nghĩa chủ trì) | Swagger OpenAPI, Postman, `MockMvc` & Fix Docker clone | *"Thêm Swagger OpenAPI, Postman collection, Controller test và fix clone chạy ngay"* | `docker-compose.yml` dùng volume `external: true` và `application.example.yml` thiếu default `OPENAI_API_KEY` gây lỗi trên máy mới; `UserServiceImpl` còn 10 stub `return null`. Nhóm sửa toàn bộ và thêm `MockMvc` test. | `pom.xml`, `OpenApiConfig.java` – `4fb4534`, `a17d921` |

---

## 4. Tổng hợp mức độ sử dụng AI

| Phần việc | Tự làm (%) | Có AI hỗ trợ (%) | Ghi chú |
| :--- | :---: | :---: | :--- |
| Thiết kế CSDL / entity | 10% | 90% | Nhóm phân tích nghiệp vụ, ra quyết định quan hệ `LAZY`/khóa ngoại/`pgvector`; AI sinh mã entity. |
| Repository / Service | 5% | 95% | Nhóm phân tích luồng, phát hiện & sửa lỗi logic (Redis rollback, lọc chiều, 3 quy tắc Tracking); AI sinh code chính. |
| Controller / REST API | 5% | 95% | Nhóm chốt contract API, mã HTTP (`400/401/403/404/409`) & `GlobalExceptionHandler`; AI sinh controller/DTO. |
| Bảo mật (Spring Security) | 10% | 90% | Nhóm thiết kế ma trận 27 quyền CRUD, thu hồi JWT & Security Firewall; AI viết cấu hình và filter. |
| Kiểm thử | 10% | 90% | Nhóm lên kịch bản test biên/lỗi, chạy `verify-system.mjs` (95/95) & bắt lỗi giao diện thật; AI sinh khung test. |
| Giao diện / tài liệu | 5% | 95% | Nhóm định hướng UI/UX, rà soát từ ngữ, thay dữ liệu thật & quyết định nội dung thuyết trình; AI sinh code FE/tài liệu. |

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

| Thành viên 1 | Thành viên 2 | Thành viên 3 | Thành viên 4 | Thành viên 5 |
| :---: | :---: | :---: | :---: | :---: |
| *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* | *(ký, ghi rõ họ tên)* |
| **Lưu Trung Nghĩa** | **Nguyễn Minh Hoàng** | **Trần Bảo Xuyên** | **Võ Ngọc Thúy Vy** | **Triệu Quốc An** |
