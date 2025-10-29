# SVG Icons Fragments

File này chứa tất cả các SVG icons được sử dụng trong ứng dụng, được tổ chức dưới dạng Thymeleaf fragments để dễ dàng tái sử dụng.

## Cách sử dụng

### 1. Import và sử dụng trong template

```html
<!-- Sử dụng th:replace để chèn icon -->
<th:block th:replace="~{fragments/svg-icons :: icon-name}"></th:block>
```

### 2. Ví dụ cụ thể

```html
<!-- Icon menu -->
<th:block th:replace="~{fragments/svg-icons :: icon-menu}"></th:block>

<!-- Icon user -->
<th:block th:replace="~{fragments/svg-icons :: icon-user}"></th:block>

<!-- Icon success -->
<th:block th:replace="~{fragments/svg-icons :: icon-success}"></th:block>
```

## Danh sách các icons có sẵn

### Navigation Icons
- `icon-menu` - Menu hamburger icon
- `icon-arrow-left` - Mũi tên trái
- `icon-arrow-right` - Mũi tên phải

### User & Account Icons
- `icon-user` - Icon người dùng (kích thước lớn)
- `icon-user-small` - Icon người dùng (kích thước nhỏ)
- `icon-logout` - Icon đăng xuất
- `icon-login` - Icon đăng nhập

### Authentication Icons
- `icon-email` - Icon email
- `icon-lock` - Icon khóa
- `icon-eye` - Icon mắt (hiển thị mật khẩu)
- `icon-eye-off` - Icon mắt gạch chéo (ẩn mật khẩu)
- `icon-shield` - Icon khiên bảo vệ

### Alert & Status Icons
- `icon-success` - Icon thành công (checkmark trong vòng tròn)
- `icon-error` - Icon lỗi (X trong vòng tròn)
- `icon-info` - Icon thông tin
- `icon-warning` - Icon cảnh báo

### Shopping & E-commerce Icons
- `icon-cart` - Icon giỏ hàng
- `icon-credit-card` - Icon thẻ tín dụng
- `icon-clipboard` - Icon clipboard/đơn hàng
- `icon-empty-cart` - Icon giỏ hàng trống

### Location Icons
- `icon-location` - Icon vị trí/địa chỉ

### Action Icons
- `icon-check` - Icon checkmark
- `icon-search` - Icon tìm kiếm
- `icon-plus` - Icon dấu cộng
- `icon-edit` - Icon chỉnh sửa
- `icon-delete` - Icon xóa
- `icon-save` - Icon lưu
- `icon-cancel` - Icon hủy

### Information Icons
- `icon-info-circle` - Icon thông tin trong vòng tròn

## Lợi ích

1. **Tái sử dụng**: Một lần định nghĩa, sử dụng ở nhiều nơi
2. **Dễ bảo trì**: Chỉ cần sửa một nơi khi cần thay đổi icon
3. **Nhất quán**: Đảm bảo tất cả các icon có cùng style và kích thước
4. **Giảm code lặp**: Không cần copy-paste SVG code nhiều lần

## Thêm icon mới

Để thêm icon mới, mở file `svg-icons.html` và thêm fragment mới:

```html
<svg th:fragment="icon-name" xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
    <!-- SVG path content -->
</svg>
```

Sau đó sử dụng như các icon khác:

```html
<th:block th:replace="~{fragments/svg-icons :: icon-name}"></th:block>
```
