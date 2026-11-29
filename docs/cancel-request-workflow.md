# Quy trình yêu cầu hủy vé của khách hàng / nhân viên

## Sử dụng

1. Khách đăng nhập, chọn **Hủy vé** trong lịch sử đặt vé hoặc trang cá nhân.
2. Nhân viên/admin đăng nhập cổng quản trị, mở **Yêu cầu hủy vé** tại `/admin/cancel-requests`.
3. Chọn **Duyệt** và xác nhận, hoặc **Từ chối** kèm lý do (1–255 ký tự).
4. Khách xem trạng thái và lý do từ chối trong lịch sử/chi tiết vé/trang cá nhân.

Danh sách và số yêu cầu trên menu tự cập nhật mỗi 30 giây khi trang đang hiển thị;
khách đang chờ duyệt cũng được cập nhật khi trở lại trang hoặc sau 30 giây.

## Quy tắc

- Yêu cầu áp dụng cho toàn bộ vé còn hiệu lực trong một booking, không phải chọn từng ghế.
- Khách chỉ gửi được yêu cầu cho booking của mình, đã thanh toán, chưa khởi hành và chưa sử dụng vé.
- Một booking chỉ có tối đa một yêu cầu `PENDING`; có thể gửi lại sau khi bị từ chối nếu vẫn đủ điều kiện.
- Khi gửi yêu cầu, booking vẫn giữ trạng thái thanh toán `PAID`/`PARTIALLY_CANCELLED`.
  Trạng thái chờ duyệt nằm trong trường `cancellationRequest`, tránh làm hỏng luồng soát vé/thanh toán.
- Duyệt: kiểm tra lại điều kiện, chuyển booking và vé còn hiệu lực sang `CANCELLED`, ghi nhân viên/thời gian xử lý.
- Từ chối: giữ nguyên booking/vé, lưu lý do từ chối riêng với lý do khách yêu cầu.
- Yêu cầu đã xử lý không được xử lý lần hai. Khóa database và unique partial index bảo vệ thao tác trùng.
- **Duyệt hủy không phải xác nhận hoàn tiền.** Tính năng này không gọi cổng hoàn tiền thật,
  không sửa bản ghi thanh toán và không thay đổi luồng hủy/hoàn tiền tự động hiện có của chatbot.

## API

Các API dùng JWT và trả `ApiResponse` (`success`, `message`, `data`).

| API | Quyền | Chức năng |
| --- | --- | --- |
| `POST /api/cancel-requests` | CUSTOMER | Body: `bookingId`, `reason` (tối đa 1000 ký tự) |
| `GET /api/cancel-requests?status=PENDING` | ADMIN / STAFF | Danh sách chờ xử lý mặc định |
| `GET /api/cancel-requests?status=ALL` | ADMIN / STAFF | Toàn bộ lịch sử; hỗ trợ riêng `APPROVED`, `REJECTED` |
| `PATCH /api/cancel-requests/{id}/resolve` | ADMIN / STAFF | Body: `isApproved` bắt buộc, `rejectReason` nếu từ chối |

Danh sách dùng DTO tường minh, không trả entity khách/nhân viên có chứa mật khẩu.
Các API lịch sử và chi tiết booking của chủ sở hữu trả thêm `cancellationRequest`
gồm `id`, `status`, `reason`, `rejectReason`, `createdAt`, `resolvedAt`.

## Cập nhật database

Khởi động lại backend sau khi cập nhật code. `CancelRequestSchemaMigration` chạy script
`src/main/resources/db/cancel-request-workflow.sql` sau Hibernate, trong transaction:

- Thêm trường lý do khách yêu cầu nếu chưa có.
- Bỏ ràng buộc unique cũ chỉ trên `cancel_requests.booking_id` (quan hệ cũ OneToOne).
- Giữ nguyên dữ liệu và chuyển lý do cũ sang trường mới cho yêu cầu đang chờ/đã duyệt.
- Tạo unique index chỉ cho yêu cầu đang chờ và index tra cứu theo trạng thái/thời gian.

Script chạy lặp được, không xóa booking/vé/yêu cầu. Không cần chạy seeder/reset database.
Với yêu cầu cũ đã bị từ chối, lý do khách ban đầu không thể phục hồi nếu trước đây đã bị ghi đè.

## Kiểm thử

Trong backend (không cần database/OpenAI):

```powershell
.\mvnw.cmd "-Dtest=CancelRequestServiceTest,CancelRequestControllerSecurityTest,BookingCancellationSummaryTest,TicketServiceVerifyTest,TicketServiceCheckInTest,DemoPaymentTest" test
```

Trong frontend:

```powershell
npm run build
python -m pip install playwright
# Mở dev server ở terminal riêng: npm run dev
python tests/cancellation_workflow_test.py
```

Browser test sử dụng Chrome/Edge đã cài hoặc Playwright Chromium. Mọi API trong browser test
được giả lập; không gửi thao tác duyệt/từ chối vào database đang phát triển.
Đặt biến `BASE_URL` nếu frontend không chạy ở `http://localhost:5173`.
