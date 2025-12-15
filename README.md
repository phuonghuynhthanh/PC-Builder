# PC Builder

Ứng dụng web hỗ trợ giới thiệu, bán linh kiện và xây dựng cấu hình PC trực tuyến. Dự án cung cấp luồng mua sắm cho khách hàng, không gian xử lý đơn/phiếu nhập cho nhân viên và các công cụ vận hành, báo cáo cho quản trị viên.

> Repository này không chứa gallery hoặc ảnh demo. Phần trình bày trực quan được tách riêng để sử dụng trên web portfolio.

## Tính năng chính

### Khách hàng

- Khám phá, tìm kiếm và lọc sản phẩm theo danh mục.
- Xem chi tiết linh kiện, giá bán và trạng thái tồn kho.
- Tạo cấu hình PC từ linh kiện hoặc chọn cấu hình có sẵn.
- Quản lý giỏ hàng, đặt hàng, thanh toán và theo dõi đơn mua.
- Cập nhật hồ sơ cá nhân và xem lịch sử đơn hàng.

### Nhân viên

- Xem và xử lý đơn hàng theo quyền được phân công.
- Theo dõi phiếu nhập và thông tin liên quan đến kho.

### Quản trị viên

- Quản lý sản phẩm, danh mục, cấu hình PC, người dùng, nhà cung cấp và voucher.
- Quản lý đơn hàng, phiếu nhập, trạng thái hoạt động và lịch sử giá.
- Xem dashboard và báo cáo về doanh thu, đơn hàng, sản phẩm, người dùng và nhập kho.

## Công nghệ sử dụng

| Nhóm | Công nghệ |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5, Spring MVC, Spring Data JPA, Spring Security |
| Server-side UI | Thymeleaf, Thymeleaf Spring Security Extras |
| Cơ sở dữ liệu | MariaDB 11.4 |
| Frontend styling | Tailwind CSS 4, daisyUI |
| Tích hợp | Cloudinary, SePay, Gemini API, JWT |
| Chạy local | Docker, Docker Compose |

## Kiến trúc tổng quan

```text
Browser
  │
  ▼
Spring MVC + Thymeleaf
  ├── Spring Security / phân quyền ADMIN, EMPLOYEE, CUSTOMER
  ├── Service layer
  ├── Spring Data JPA
  └── MariaDB

External services: Cloudinary · SePay · Gemini API
```

## Yêu cầu môi trường

- Java 21
- Node.js (chỉ cần khi phát triển/generate CSS cục bộ)
- Docker Desktop và Docker Compose để chạy stack container
- Tài khoản/cấu hình Cloudinary, SePay và Gemini nếu sử dụng đầy đủ tích hợp ngoài

## Chạy nhanh bằng Docker

1. Tạo file cấu hình môi trường từ mẫu:

   ```powershell
   Copy-Item .env.production.example .env.production
   ```

2. Mở `.env.production` và thay toàn bộ giá trị mẫu, tối thiểu gồm:

   ```env
   DB_PASSWORD=<mat-khau-database>
   DB_ROOT_PASSWORD=<mat-khau-root-database>
   DEMO_ADMIN_PASSWORD=<mat-khau-admin-demo>
   DEMO_EMPLOYEE_PASSWORD=<mat-khau-nhan-vien-demo>
   DEMO_CUSTOMER_PASSWORD=<mat-khau-khach-hang-demo>
   CLOUDINARY_CLOUD_NAME=<cloud-name>
   CLOUDINARY_API_KEY=<api-key>
   CLOUDINARY_API_SECRET=<api-secret>
   CLOUDINARY_URL=<cloudinary-url>
   SEPAY_ACCOUNT=<so-tai-khoan>
   SEPAY_BANK=<ngan-hang>
   GEMINI_API_KEY=<api-key>
   JWT_SECRET=<secret-ngau-nhien-it-nhat-32-byte>
   ```

3. Build và khởi động ứng dụng:

   ```powershell
   docker compose --env-file .env.production up -d --build
   docker compose --env-file .env.production ps
   ```

4. Mở ứng dụng tại [http://localhost:8080/pcbuilder/](http://localhost:8080/pcbuilder/).

Xem log khi cần:

```powershell
docker compose --env-file .env.production logs -f --tail=200 app
```

Dừng container nhưng giữ dữ liệu MariaDB:

```powershell
docker compose --env-file .env.production stop
```

> Không chạy `docker compose down -v` nếu chưa sao lưu database, vì tham số `-v` sẽ xóa volume dữ liệu.

## Chạy local trên Windows

File `.env` cục bộ phải có cấu hình datasource, Cloudinary, Gemini, SePay và JWT. Sau đó chạy:

```powershell
.\scripts\start-local.ps1
```

Ứng dụng mặc định chạy ở [http://localhost:8081/pcbuilder/](http://localhost:8081/pcbuilder/).

Dừng ứng dụng:

```powershell
.\scripts\stop-local.ps1
```

Để dừng thêm database local:

```powershell
.\scripts\stop-local.ps1 -StopDatabase
```

## Phát triển giao diện

CSS được xây dựng từ `src/main/frontend/app.css` sang `src/main/resources/static/css/app.css`.

```powershell
npm install
npm run build:css
```

Theo dõi thay đổi CSS trong lúc phát triển:

```powershell
npm run watch:css
```

## Dữ liệu mẫu và tài khoản demo

Đặt `APP_DEMO_DATA_ENABLED=true` trong môi trường Docker để import dữ liệu mẫu khi database rỗng. Khi khởi động, dự án luôn đảm bảo ba tài khoản demo sau tồn tại, đúng quyền và đang hoạt động:

| Vai trò | Tài khoản | Mật khẩu lấy từ |
| --- | --- | --- |
| Quản trị viên | `admin` | `DEMO_ADMIN_PASSWORD` |
| Nhân viên | `employee` | `DEMO_EMPLOYEE_PASSWORD` |
| Khách hàng | `user` | `DEMO_CUSTOMER_PASSWORD` |

Không sử dụng mật khẩu demo yếu hoặc dữ liệu thanh toán thật khi trình diễn dự án.

## Kiểm tra

Biên dịch ứng dụng:

```powershell
.\mvnw.cmd -DskipTests compile
```

Chạy test (cần cấu hình datasource phù hợp cho môi trường test):

```powershell
.\mvnw.cmd test
```

## Bảo mật cấu hình

- Không commit `.env`, `.env.production`, API key hoặc JWT secret.
- Chỉ dùng `SEPAY_DEMO_MODE=true` khi trình diễn portfolio để tránh giao dịch thật.
