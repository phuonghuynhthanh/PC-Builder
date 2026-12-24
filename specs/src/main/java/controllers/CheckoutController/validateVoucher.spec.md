# `CheckoutController.validateVoucher`

## Mục tiêu

Khi mua ngay, tổng tiền sau khi áp mã phải tính trên những món đang hiện ở trang thanh toán.

## Bối cảnh

Trang thanh toán dùng chung cho bốn lối vào: giỏ hàng, mua ngay một món, mua cấu hình có sẵn và mua bộ tự dựng. `validateVoucher` luôn lấy tổng của giỏ hàng, nên ba lối mua ngay hiện sai tổng tiền và có thể nhận hoặc từ chối mã sai. Đơn tạo ra vẫn đúng vì `OrderServiceImpl` tự tính lại.

```mermaid
sequenceDiagram
    participant T as Trang thanh toán
    participant C as validateVoucher
    participant P as ProductService
    T->>C: voucherCode, productIds, quantity
    alt có productIds
        C->>P: lấy giá hiện tại từng món
    else giỏ hàng
        C->>C: lấy tổng của giỏ
    end
    C-->>T: tiền giảm, tổng tiền
```

## Hành vi mong muốn

- Có `productIds`: tổng tạm tính là tổng giá hiện tại nhân `quantity` (mặc định 1).
- Không có `productIds`: dùng tổng giỏ hàng như cũ.
- Món không tồn tại hoặc chưa có giá: trả `success = false` kèm lời báo.
- `quantity` nhỏ hơn 1: trả `success = false`.

## Trade-off

| Phương án | Được | Mất |
| --- | --- | --- |
| **Gửi mã sản phẩm, máy chủ tính giá (chọn)** | Không tin số tiền từ trình duyệt | Thêm truy vấn giá |
| Gửi thẳng tạm tính | Ít mã hơn | Người dùng sửa được số tiền để qua mức tối thiểu |

## Kiểm tra

- `CheckoutControllerTest`: mua bộ tự dựng khi giỏ có hàng khác; mua từ giỏ; số lượng sai.
- Chạy thật: bộ 29.010.000 đ, mã `KHAITRUONG100K`, tổng còn 28.910.000 đ.
