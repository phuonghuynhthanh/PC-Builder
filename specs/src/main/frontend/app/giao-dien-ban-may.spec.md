# Spec: giao-dien-ban-may

Phạm vi: `src/main/frontend/app.css`, `src/main/resources/templates/**`, `src/main/resources/static/**`.
Loại: feature. Chế độ: tự động.

## 1. Mục tiêu

PC Builder kiểm tra linh kiện có lắp được với nhau không, nhưng giao diện cũ trông như một trang mẫu màu xanh dương và giấu phần hay nhất trong một dòng chữ nhỏ. Bản mới lấy **bo mạch chủ** làm hình ảnh trung tâm: mỗi khe trên bo mạch sáng lên khi người dùng chọn đúng linh kiện.

## 2. Bối cảnh và kiến thức

Trang được dựng ở máy chủ bằng Thymeleaf. `app.css` là nguồn Tailwind 4 và daisyUI, Docker biên dịch nó khi build. Vì mọi trang đều dùng chung lớp ngữ nghĩa (`bg-base-100`, `text-primary`, `app-surface`), đổi biến màu ở một chỗ là đổi được cả ba khu vực khách, nhân viên và quản trị.

```mermaid
flowchart LR
  A[app.css: biến màu, thành phần] --> B[layout khách]
  A --> C[layout nhân viên]
  A --> D[layout quản trị]
  E[fragments/board.html] --> F[Trang chủ]
  E --> G[Trang tự dựng máy]
```

## 3. Hành vi

1. Nền than chì, chữ sáng, một màu nhấn hổ phách. Màu xanh lá, đỏ, xanh dương chỉ dùng cho trạng thái.
2. Tiêu đề dùng Chakra Petch, nội dung dùng Be Vietnam Pro. Phông nằm trong ứng dụng, không tải từ ngoài.
3. Trang chủ mở đầu bằng bo mạch với các khe sáng lần lượt; sau đó là các quy tắc tương thích, cấu hình đề xuất và linh kiện.
4. Trang tự dựng máy: chọn linh kiện nào thì khe tương ứng sáng, bỏ chọn thì tắt. Quy tắc lọc giữ nguyên.
5. Khung chat dùng cùng bộ màu, nút có nhãn cho trình đọc màn hình.
6. Không đổi đường dẫn, tên trường biểu mẫu, phân quyền và cách tính tiền.

```mermaid
sequenceDiagram
  participant K as Khách
  participant S as Ô chọn linh kiện
  participant B as Bo mạch
  K->>S: chọn CPU
  S->>S: lọc mainboard khác socket
  S->>B: thêm lớp is-on cho khe CPU
```

## 4. Quyết định

| Lựa chọn | Được | Mất |
| --- | --- | --- |
| **Đổi biến màu và lớp ngữ nghĩa** (chọn) | ba khu vực đồng bộ, ít sửa logic | phải dọn các lớp màu viết thẳng trong template |
| Viết lại từng trang | tự do hoàn toàn | 13.000 dòng template, dễ hỏng biểu mẫu |

| Lựa chọn | Được | Mất |
| --- | --- | --- |
| **Nền tối** (chọn, tự động, cần xem lại) | hợp ảnh linh kiện vốn chụp nền tối, khe sáng nổi rõ | bảng số liệu quản trị cần tương phản cẩn thận |
| Nền sáng | quen thuộc | hiệu ứng khe sáng mất tác dụng |

## 5. Tiêu chí nghiệm thu

- axe không còn lỗi ở 1440, 768 và 375 px trên các trang chính của ba vai trò; không tràn ngang.
- `impeccable detect` không còn phát hiện chưa giải thích.
- Dựng được máy, đặt được hàng, duyệt được đơn trên bản chạy bằng Docker.

## Lỗi phát hiện khi chạy thử, sửa cùng việc này

Mỗi mục dưới đây được tìm ra khi chạy trọn luồng trên trình duyệt.

| Hiện tượng | Nguyên nhân | Cách sửa |
| --- | --- | --- |
| Thêm cấu hình tự dựng vào giỏ báo thành công nhưng giỏ không đổi | người đã đăng nhập vẫn bị ghi vào giỏ trong session | có tài khoản thì ghi vào giỏ trong CSDL |
| Trang tạo đơn tại quầy lỗi 500 | entity `Product` có quan hệ vòng nên không chuyển sang JSON được | chỉ gửi ba trường form cần |
| Trang thanh toán không chọn sẵn cách trả tiền | `th:field` ghi đè thuộc tính `checked` | mặc định `COD` trong `CheckoutRequest` |
| Báo cáo doanh thu 30 ngày chỉ có một điểm | luôn gom theo tháng | khoảng từ 90 ngày trở xuống gom theo ngày |

Giới hạn còn lại: biểu đồ doanh thu theo thời gian luôn lấy 12 tháng gần nhất, bộ chọn khoảng thời gian chỉ đổi cách gom.
