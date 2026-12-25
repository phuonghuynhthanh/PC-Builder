# Spec: tui-chong-tinh-dien

Phạm vi: `src/main/frontend/app.css`, `src/main/resources/templates/**`, `src/main/resources/static/**`.
Loại: refactor giao diện. Chế độ: tự động. Bảng màu do agent chọn (tự động, cần xem lại).

## 1. Mục tiêu

Làm lại giao diện PC Builder với bảng màu có lý do riêng. Nền gần đen với một màu hổ phách là công thức mà công cụ AI hay sinh ra cho mọi trang công nghệ. Ảnh linh kiện cũng chìm vào nền.

## 2. Bối cảnh và kiến thức

Hình ảnh gốc: Túi chống tĩnh điện màu hồng mà ai mở linh kiện cũng thấy, đặt cạnh lớp phủ xanh của bo mạch.

"AI Slop" ở đây là những lựa chọn xuất hiện vì quen tay: nền gần đen với một màu chói, nền kem với xanh rừng hoặc cam đất, tím chuyển xanh, chữ nhỏ viết hoa phía trên mọi tiêu đề, lưới thẻ giống hệt nhau. Cách tránh là lấy màu từ một vật có thật trong việc mà ứng dụng phục vụ.

```mermaid
flowchart LR
  A[Vật có thật] --> B[Biến màu theo vai trò]
  B --> C[Thành phần dùng chung]
  C --> D[Các màn hình]
```

## 3. Hành vi

| Vai trò | Màu |
| --- | --- |
| nền trang | `#ffffff` |
| mặt túi, dải lớn và khung chọn | `#f7dde4` |
| viền túi | `#dba6b5` |
| chữ | `#16211d` |
| chữ phụ | `#4c5a54` |
| hành động, khe đã lắp | `#0b5d45` |
| khe trống | `#c9d3ce` |

1. Sáng toàn bộ, ba khu khách, nhân viên, quản trị dùng chung.
2. Bo mạch ở trang chủ và trang tự dựng: mặt bo xanh lá, khe đã lắp có màu thật của linh kiện, khe trống xám.
3. Khu quản trị nền trắng, thanh bên hồng nhạt; bảng số liệu không tô hồng.
4. Màu nằm trong biến theo vai trò; template và component không viết mã màu thẳng.
5. Không đổi chức năng, đường dẫn, tên trường biểu mẫu, quyền hạn, nội dung dữ liệu.

## 4. Quyết định

| Lựa chọn | Được | Mất |
| --- | --- | --- |
| **Bảng màu mới và sửa bố cục màn chính** (chọn) | khác hẳn bản cũ, chức năng giữ nguyên | phải quay lại video |
| Chỉ đổi giá trị biến màu | nhanh | bố cục cũ vẫn mang nét trang mẫu |

## 5. Tiêu chí nghiệm thu

- Dựng Docker thành công, mvn test xanh.
- `impeccable detect` không còn mục nào chưa giải thích; axe không có lỗi mức serious trở lên ở 1440, 768 và 375 px; không tràn ngang.
- Đi trọn luồng chính trên bản chạy thật.
