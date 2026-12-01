# Báo cáo thống kê và theme Đơn đặt vé

## Phạm vi và định nghĩa

Trang `/admin/reports` dùng API báo cáo riêng, không suy ra tổng số liệu từ 200 đơn gần nhất.
Toàn bộ KPI, biểu đồ, bảng tuyến, thống kê hủy và file xuất dùng cùng bộ lọc:

- `from`, `to`: khoảng **ngày tạo booking**, tính cả hai đầu, giờ `Asia/Ho_Chi_Minh`.
- `routeId`: tuyến xe; bỏ trống để lấy mọi tuyến.
- `status`: `ALL`, `PAID`, `PARTIALLY_CANCELLED`, `COMPLETED`, `PENDING_PAYMENT`, `CANCELLED`, `CANCEL_REQUESTED`.
- `paymentMethod`: `ALL` hoặc phương thức được ghi nhận trong bảng payments.
- `groupBy`: `DAY`, `WEEK` (thứ Hai), `MONTH`.

Mặc định là 30 ngày gần nhất, tối đa 366 ngày/lần. Kỳ đối chiếu là khoảng ngay trước đó,
cùng số ngày và điều kiện lọc. Khi kỳ trước chưa có khoản thu, không tạo phần trăm tăng trưởng giả.
Khách/chuyến là số khách/chuyến duy nhất **có đơn trong bộ lọc**, không phải tổng tài khoản/chuyến toàn hệ thống.

**Thu ghi nhận không phải lợi nhuận, tiền vé còn hiệu lực hay đối soát ngân hàng:**

- Lấy số tiền từ bản ghi payment thành công, không tự coi `booking.totalPrice` là tiền đã thu.
- `DEMO_SIMULATION` / `SIMULATED_PAID` được tách riêng, không cộng vào khoản thu không-demo.
- Phí hủy và tiền hoàn trong `cancellation_financial_records` hiện là mô phỏng, hiển thị riêng;
  không cộng phí/trừ tiền hoàn lần nữa vào tổng payment.
- Trạng thái `REFUNDED` cũ do chatbot mô phỏng hoàn tiền không chứng minh giao dịch ngân hàng đã hoàn.
  Khoản payment không-demo gốc vẫn được giữ trong thu ghi nhận; hệ thống chưa có sổ đối soát hoàn tiền thật.
- Duyệt hủy của nhân viên không làm giảm số tiền đã thu khi chưa có giao dịch hoàn tiền thật.

Thống kê hủy lấy yêu cầu trên các booking thuộc bộ lọc. Thời gian xử lý trung bình chỉ tính
yêu cầu đã xử lý bởi nhân viên, không lấy thời gian xử lý tự động của chatbot làm trung bình nhân viên.
API thống kê doanh thu cũ vẫn giữ nguyên để không phá các màn hình khác và dùng định nghĩa cũ.

## API và quyền

Cả hai API đều yêu cầu JWT có authority `VIEW_STATISTICS`, không yêu cầu thêm `MANAGE_TICKET`:

```text
GET /api/admin/reports/overview?from=2026-11-01&to=2026-11-30&groupBy=DAY&page=0&size=10
GET /api/admin/reports/export?from=2026-11-01&to=2026-11-30&groupBy=DAY
```

Trả `ApiResponse`. DTO chỉ chứa trường cần cho báo cáo, không serialize mật khẩu/entity tài khoản.
Overview có phân trang (1–100 đơn/trang); tổng số liệu không bị giới hạn bởi trang hiện tại.
Các truy vấn trong một báo cáo dùng transaction read-only, repeatable-read để có cùng snapshot.

Export trả toàn bộ đơn trong bộ lọc và các yêu cầu hủy liên quan. Tối đa 5000 đơn/lần;
nếu vượt giới hạn, trả lỗi yêu cầu thu hẹp bộ lọc, **không âm thầm cắt dữ liệu**.

## Excel / PDF

- Excel là `.xlsx` thật, không đổi đuôi CSV: các tab đơn vé, yêu cầu hủy, tổng quan, thời gian và tuyến.
  Các số tiền là số, điện thoại là chuỗi giữ số 0 đầu; tổng và bảng nhóm có công thức với giá trị cache.
- PDF A4 ngang, chia trang theo chiều cao bảng, giữ tiếng Việt bằng render font trình duyệt;
  không chụp một trang dashboard dài rồi cắt mất các đơn cuối.
- PDF tối đa 1000 đơn/lần để tránh tải quá nặng trên trình duyệt; dùng Excel cho khoảng lớn hơn.
- File ghi khoảng ngày, bộ lọc, thời điểm chốt và chú thích tiền mô phỏng.
- Nút xuất bị khóa khi bộ lọc chưa áp dụng, đang tải hoặc báo cáo gặp lỗi.
- ExcelJS chỉ tải khi xuất Excel; dependency `uuid` của ExcelJS được override sang bản vá `11.1.1`.

## Theme

Report dùng slate trực tiếp. Trang đơn đặt vé cũ dùng theme tương thích có scope
`.admin-ticket-theme` tại `src/features/admin/styles/ticket-theme.css` để giữ nguyên nghiệp vụ
POS, soát vé, đổi ghế và danh sách hành khách. Portal POS được gắn scope riêng.
Nền QR vẫn trắng để giữ độ tương phản; các trang đặt vé công khai không bị đổi theme.

## Kiểm thử

```powershell
# Backend
.\mvnw.cmd "-Dtest=ReportServiceTest,ReportControllerSecurityTest,RevenueStatisticsTest,CancelRequestServiceTest,CancelRequestControllerSecurityTest,BookingCancellationSummaryTest" test

# Frontend (dev server ở terminal khác: npm run dev)
npm run build
npm audit --omit=dev
python -m pip install playwright openpyxl pymupdf
python tests/report_workflow_test.py
```

Browser tests dùng API giả lập, tải và kiểm tra file xuất, kiểm tra theme desktop/mobile;
không gửi giao dịch vào database thật. Khởi động lại backend để đăng ký controller báo cáo mới;
không cần reset hoặc seed database.
