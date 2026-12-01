# NHẬT KÝ SỬ DỤNG AI – ĐỒ ÁN MÔN HỌC
**Lập trình WWW (Java) – Mẫu dành cho sinh viên**

## 1. Thông tin nhóm

| Thông tin | Nội dung |
| :--- | :--- |
| **Tên đề tài** | VEXE – Website giới thiệu, bán vé xe trực tuyến (Tích hợp Vector AI & Tracking hành vi) |
| **Mã nhóm / Lớp** | Nhóm 01 – Đồ án môn Lập trình WWW (Java) – Khoa CNTT, ĐH Công nghiệp TP.HCM |
| **Giảng viên hướng dẫn** | Đặng Thị Thu Hà |
| **Link repository Git** | Backend: https://github.com/NghiaLuuu/Nhom01_WWW_Backend<br>Frontend: https://github.com/NghiaLuuu/Nhom01_WWW_Frontend |
| **Thành viên (MSSV – Họ tên – Vai trò)** | 1. `21058181` – **Lưu Trung Nghĩa** (Nhóm trưởng – Kiến trúc CSDL & hệ thống, Auth/OTP, RBAC, Vector AI, Chatbot, Tracking & Recommendation)<br>2. `22659081` – **Nguyễn Minh Hoàng** (Core Business – Đặt vé, Giữ chỗ 5 phút, Thanh toán, Vé điện tử, Usecase)<br>3. `21078421` – **Trần Bảo Xuyên** (Tra cứu chuyến, Sơ đồ ghế 2 tầng `SeatMap`, `TripService`, Trang giới thiệu)<br>4. `22653241` – **Võ Ngọc Thúy Vy** (Quản lý Xe, Tuyến xe, Chuyến xe, Sơ đồ Class Diagram)<br>5. `21048321` – **Triệu Quốc An** (Quản lý Nhân viên & Khách hàng, Quy trình duyệt hủy vé, Thống kê doanh thu) |
| **Công cụ AI đã dùng** | ☑ ChatGPT &nbsp;&nbsp; ☐ Claude &nbsp;&nbsp; ☑ Gemini &nbsp;&nbsp; ☑ GitHub Copilot &nbsp;&nbsp; ☐ Cursor |

---

## 2. Lưu ý khi ghi nhật ký
- Ghi theo từng giai đoạn trong quá trình làm, đối chiếu trực tiếp với mã nguồn và lịch sử commit trên 2 repository.
- Không chỉ liệt kê prompt mà ghi rõ **AI sai ở đâu / nhóm đã kiểm tra và sửa như thế nào**.

---

## 3. Bảng nhật ký

| # | Ngày | Người dùng | Mục đích | Prompt chính | AI sai ở đâu / nhóm đã sửa gì | File / commit |
| :-: | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | 09/08/2026 | `21058181` – Lưu Trung Nghĩa | Thiết kế các bảng dữ liệu đặt vé (Chuyến xe, Đơn đặt, Vé, Ghế) | *"Thiết kế các lớp dữ liệu JPA cho hệ thống đặt vé xe khách"* | AI tự ý tải hết dữ liệu liên kết cùng lúc (`EAGER`) và để vòng lặp lồng nhau làm lỗi xuất JSON. Nhóm chỉnh lại sang tải khi cần (`LAZY`) và chặn vòng lặp. | `Booking.java`, `Ticket.java` – `4c4aee1` |
| 2 | 13/08/2026 | `21058181` – Lưu Trung Nghĩa & `22659081` – Nguyễn Minh Hoàng | Giữ ghế 5 phút chống đặt trùng khi nhiều người mua cùng lúc | *"Viết chức năng giữ ghế tạm thời 5 phút trên Redis khi khách chọn chỗ"* | Nếu khách chọn 2 ghế mà ghế thứ 2 bị trùng, code AI không tự nhả ghế thứ 1 ra làm ghế bị kẹt suốt 5 phút. Nhóm bổ sung cơ chế tự trả lại toàn bộ ghế vừa giữ khi có lỗi. | `SeatHoldRedisServiceImpl.java` – `f675ae5` |
| 3 | 19/08/2026 | `21058181` – Lưu Trung Nghĩa & `22653241` – Võ Ngọc Thúy Vy | Ghi nhật ký thao tác hệ thống, làm mới đăng nhập & báo lỗi | *"Ghi lịch sử thao tác người dùng và xử lý thông báo lỗi chung cho API"* | AI lưu cả mật khẩu thô vào nhật ký và chưa có cách hủy phiên đăng nhập cũ khi đổi quyền. Nhóm che dữ liệu nhạy cảm, thêm mã kiểm tra phiên và chuẩn hóa mã lỗi trả về. | `GlobalExceptionHandler.java` – `ac77d8d`, `982647b` |
| 4 | 27–29/10/2026 | `22659081` – Nguyễn Minh Hoàng & `21058181` – Lưu Trung Nghĩa | Tìm chuyến xe bằng câu hỏi tiếng Việt tự nhiên (Vector AI) | *"Cấu hình tìm kiếm ngữ nghĩa trong PostgreSQL để hiểu câu hỏi đặt vé tiếng Việt"* | Tìm kiếm AI thuần túy bị nhầm chiều đi và chiều về (hỏi Sài Gòn đi Đà Lạt lại ra cả chuyến Đà Lạt về Sài Gòn). Nhóm tự chuẩn hóa tên địa danh và lọc cứng đúng chiều đi – đến. | `PgVectorSearchService.java` – `aff9187`, `c7263f2` |
| 5 | 30/10/2026 | `21058181` – Lưu Trung Nghĩa & `22653241` – Võ Ngọc Thúy Vy | Theo dõi khách đang xem trang hay treo tab & gom hành trình | *"Đếm thời gian khách xem trang và gom các thao tác thành từng hành trình"* | AI chỉ lấy giờ đóng trừ giờ mở nên khách mở tab bỏ đó vẫn bị tính là đang xem. Nhóm tách riêng thời gian thao tác thật với thời gian chờ, và tự viết 3 quy tắc tách hành trình. | `TrackingServiceImpl.java` – `cad7b38`, `67cccb4` |
| 6 | 02/11/2026 | `22659081` – Nguyễn Minh Hoàng & `21058181` – Lưu Trung Nghĩa | Chặn Chatbot trả lời chuyến cũ & hỏi thông tin nhạy cảm | *"Lọc bỏ chuyến xe đã chạy và chặn người dùng hỏi thông tin mật qua Chatbot"* | AI trả về cả các chuyến xe đã chạy từ ngày trước và gửi thẳng câu hỏi nhạy cảm (hỏi mật khẩu, doanh thu) cho mô hình AI. Nhóm thêm lớp tường lửa chặn trước và lọc chuyến sắp chạy. | `ChatbotService.java` – `e85921e`, `0153f47` |
| 7 | 27–29/11/2026 | `22659081` – Nguyễn Minh Hoàng & `21048321` – Triệu Quốc An | Quy trình duyệt hủy vé & báo cáo doanh thu tách tiền thật/thử nghiệm | *"Hoàn thiện luồng khách gửi yêu cầu hủy vé và báo cáo thống kê doanh thu"* | AI ban đầu gộp chung tiền bán vé thật với tiền hoàn thử nghiệm và không mở lại ghế trống sau khi hủy. Nhóm tách riêng bảng đối soát và trả lại ghế trống ngay khi hủy vé. | `CancelRequestServiceImpl.java` – `291d259`, `20bcaa3` |
| 8 | 29/11/2026 | `21058181` – Lưu Trung Nghĩa | Tách 27 quyền chi tiết cho nhân viên & thay dữ liệu giả ở trang Admin | *"Tách quyền xem/thêm/sửa/xóa cho từng chức năng và kiểm tra dữ liệu trang quản trị"* | AI gộp chung tất cả quyền trong 1 mục nên không thể cấp quyền chỉ xem báo cáo mà cấm xuất file, đồng thời để sẵn số liệu giả. Nhóm tách thành 27 quyền riêng và nối dữ liệu thật. | `RoleServiceImpl.java` – `0f3c62b`, `c5edf42` |
| 9 | 01/12/2026 | `21078421` – Trần Bảo Xuyên & `21058181` – Lưu Trung Nghĩa | Hoàn thiện tạo/sửa chuyến xe & sơ đồ chọn ghế 2 tầng | *"Làm chức năng tạo/sửa chuyến xe, xem ghế trống/giữ chỗ và vẽ sơ đồ ghế 2 tầng"* | Sơ đồ ghế AI viết bị thiếu cách chia 5 cột ở hàng cuối xe 34–40 chỗ khiến 2 ghế cuối bị ép nhỏ vào lối đi, và nhận nhầm xe Limousine 24 chỗ. Nhóm chạy thử trên web, phát hiện và sửa lại. | `SeatMap.tsx`, `TripServiceImpl.java` – `47d800a`, `a274d9d` |
| 10 | 01/12/2026 | Cả nhóm (Nghĩa chủ trì) | Tài liệu API Swagger, Postman, kiểm thử & sửa lỗi chạy Docker | *"Thêm trang tài liệu Swagger, file Postman, kiểm thử API và kiểm tra cài đặt từ đầu"* | File Docker cũ đặt cấu hình ổ đĩa riêng và file mẫu thiếu giá trị dự phòng nên máy mới tải về sẽ bị lỗi khi chạy. Nhóm sửa lại để tải về là chạy được ngay, xóa các hàm bỏ trống và thêm test. | `pom.xml`, `OpenApiConfig.java` – `4fb4534`, `a17d921` |
| 11 | 01/12/2026 | `22653241` – Võ Ngọc Thúy Vy & `21058181` – Lưu Trung Nghĩa | Hoàn thiện kiểm tra trùng lặp, vòng đời trạng thái & kiểm thử Quản lý Xe / Tuyến / Chuyến | *"Bổ sung validate trùng biển số, trùng tuyến, trùng lịch xe, trạng thái chuyến xe và giao diện cấu hình ghế"* | Khi audit và chạy thử trên trình duyệt/API, nhóm phát hiện `step="0.5"` trên form Tuyến đường chặn lưu các tuyến có thời gian lẻ (như `3.3h`), `max="60"` ở form Xe xung đột với giới hạn `100` ghế, và check trùng lịch xe chỉ quét đối xứng theo độ dài chuyến mới nên bỏ sót chuyến dài đang chạy. Nhóm đã sửa toàn bộ và bổ sung `RouteServiceTest`, `VehicleServiceTest`, `SeatServiceTest`, Swagger `@Tag` và Postman. | `RouteManagement.tsx`, `VehicleManagement.tsx`, `TripServiceImpl.java`, `RouteServiceTest.java` |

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
