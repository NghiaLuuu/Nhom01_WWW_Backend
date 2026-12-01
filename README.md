# 🚌 VEXE — Hệ Thống Đặt Vé Xe Khách Trực Tuyến (Backend)

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen.svg)
![Java](https://img.shields.io/badge/Java-17%2B%20(21)-blue.svg)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16%20%2B%20pgvector-blue.svg)
![Redis](https://img.shields.io/badge/Redis-7-red.svg)
![Swagger](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D.svg)

> **Đồ án môn học:** Lập trình WWW (Java) — **Nhóm 01** (Khoa CNTT, ĐH Công nghiệp TP.HCM)  
> **Mô tả:** Backend REST API xử lý đặt vé chống trùng ghế (Redis Lock), thanh toán & xuất vé QR ZXing, tìm kiếm & tư vấn Chatbot RAG (`pgvector` + Spring AI), theo dõi hành vi khách hàng (`Tracking` + `Recommendation` 6 nhóm khách), phân quyền chi tiết 27 quyền CRUD và báo cáo đối soát.

---

## 🌟 Tính Năng & Kiến Trúc Cốt Lõi

- **Kiến trúc 3 tầng chuẩn mực:** `Controller` → `Service` → `Repository` với Spring Security + JWT (Access + Refresh Token, thu hồi phiên khi đổi quyền) và `@ControllerAdvice` xử lý lỗi tập trung.
- **Giữ chỗ Redis 5 phút (`SeatHoldRedisServiceImpl`):** Dùng `setIfAbsent` nguyên tử kết hợp hoàn tác toàn bộ nếu trùng ghế trong đơn nhiều chỗ.
- **Vector AI & Chatbot RAG (`aivector`, `chatbot`):** Dùng chung PostgreSQL (`pgvector` 1536 chiều, chỉ mục HNSW Cosine), lọc cứng chiều đi–đến tiếng Việt (`VietnameseLocationNormalizer`), tường lửa chặn câu hỏi nhạy cảm & điều phối 6 intent.
- **Tracking & Gợi ý (`tracking`, `recommendation`):** Phân biệt `ONLINE ≤ 2p` / `IDLE 2–5p` / `OFFLINE > 5p`, gộp phiên vãng lai, tách hành trình A–Z theo 3 quy tắc, chấm điểm lai `0.60 × Persona + 0.40 × pgvector` + Dual-Anchor GPS.
- **Phân quyền 27 quyền CRUD × 8 phân hệ & Báo cáo:** Kiểm tra quyền trên từng API (`@PreAuthorize`) và lưu vết `AuditLog` qua Hibernate Listener.

---

## ⚙️ Yêu Cầu Môi Trường

- **Java 17** hoặc **Java 21** (khuyên dùng Java 21)
- **Docker & Docker Compose** *(để khởi chạy PostgreSQL `pgvector` + Redis chỉ bằng 1 lệnh)*
- **Maven** *(hoặc dùng sẵn wrapper `.\mvnw.cmd` / `./mvnw` trong repo)*

---

## 🚀 Hướng Dẫn Cài Đặt & Chạy Nhanh (Clone về là chạy được)

### Bước 1: Khởi chạy PostgreSQL (`pgvector`) & Redis bằng Docker
Mở terminal tại thư mục gốc `Nhom01_WWW_Backend`:
```bash
docker compose up -d postgres_db_local redis_local
```
- PostgreSQL (`pgvector:0.8.7-pg16`) lắng nghe tại cổng **`6666`** (DB: `busbooking`, user/pass: `postgres` / `postgres`).
- Redis lắng nghe tại cổng **`6379`**.

### Bước 2: Tạo file cấu hình `application.yml`
Sao chép file mẫu `src/main/resources/application.example.yml` thành `src/main/resources/application.yml`:
```bash
# Windows PowerShell
Copy-Item src/main/resources/application.example.yml src/main/resources/application.yml

# macOS / Linux
cp src/main/resources/application.example.yml src/main/resources/application.yml
```
*(Nếu dùng tính năng Chatbot/Embedding OpenAI, đặt biến môi trường `OPENAI_API_KEY` hoặc điền vào `application.yml`.)*

### Bước 3: Chạy ứng dụng Spring Boot
```bash
# Windows
.\mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```
Khi khởi động lần đầu, `DataSeeder` và `DemoPersonaDataSeeder` sẽ tự động tạo dữ liệu mẫu (tài khoản, phân quyền, tuyến đường, xe, ghế, chuyến xe).

---

## 📚 Tài Liệu API (Swagger / OpenAPI) & Postman

- **Swagger UI:** http://localhost:8080/swagger-ui/index.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs
- **Postman Collection:** Import file `docs/postman/VEXE_API.postman_collection.json` và environment `docs/postman/VEXE_Local.postman_environment.json`.

### Tài khoản Demo có sẵn
| Vai trò | Email | Mật khẩu |
| :--- | :--- | :--- |
| **Admin (Toàn quyền)** | `admin@vexe.vn` | `123456` |
| **Nhân viên điều phối** | `staff3@vexe.vn` | `123456` |
| **Khách hàng** | `luutrungnghia19012003@gmail.com` | `123456` |

---

## 🧪 Chạy Kiểm Thử Tự Động

```bash
# Chạy toàn bộ unit & integration test
.\mvnw.cmd test

# Chạy riêng bộ test Controller (MockMvc)
.\mvnw.cmd -Dtest="*ControllerTest" test
```
