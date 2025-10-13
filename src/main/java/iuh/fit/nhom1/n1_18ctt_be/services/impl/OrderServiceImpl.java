package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.dtos.CartItemDTO;
import iuh.fit.nhom1.n1_18ctt_be.dtos.CheckoutRequest;
import iuh.fit.nhom1.n1_18ctt_be.dtos.GuestOrderRequest;
import iuh.fit.nhom1.n1_18ctt_be.models.*;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.HotPCConfigRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderDetailRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.VoucherRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import iuh.fit.nhom1.n1_18ctt_be.services.OrderService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductPriceService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import iuh.fit.nhom1.n1_18ctt_be.services.UserService;
import iuh.fit.nhom1.n1_18ctt_be.services.VoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ProductRepository productRepository;
    private final VoucherRepository voucherRepository;
    private final CartService cartService;
    private final VoucherService voucherService;
    private final ProductService productService;
    private final ProductPriceService productPriceService;
    private final HotPCConfigRepository hotPCConfigRepository;
    private final UserService userService;

    @Override
    public List<Order> findAllOrders() {
        return orderRepository.findAll();
    }

    @Override
    @Transactional
    public Order createOrderFromCart(User user, CheckoutRequest request) {
        // Lấy cart items từ database
        List<CartItemDTO> cartItems = cartService.getCartItems(user);
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng trống");
        }

        // Validate tồn kho cho từng sản phẩm
        for (CartItemDTO cartItem : cartItems) {
            Optional<Product> productOpt = productRepository.findById(cartItem.getProductId());
            if (productOpt.isEmpty()) {
                throw new IllegalArgumentException("Sản phẩm không tồn tại: " + cartItem.getProductName());
            }

            Product product = productOpt.get();
            if (product.getStatus() != ProductStatus.ACTIVE) {
                throw new IllegalArgumentException("Sản phẩm không khả dụng: " + cartItem.getProductName());
            }

            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new IllegalArgumentException(
                    String.format("Sản phẩm %s chỉ còn %d sản phẩm trong kho", 
                        cartItem.getProductName(), product.getStockQuantity()));
            }
        }

        // Tính tổng tiền ban đầu
        BigDecimal subtotal = cartService.getCartTotal(user);
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        Voucher voucher = null;

        // Validate và áp dụng voucher nếu có
        if (request.getVoucherCode() != null && !request.getVoucherCode().trim().isEmpty()) {
            voucher = voucherService.validateVoucher(request.getVoucherCode().trim(), subtotal);
            voucherDiscount = voucherService.calculateDiscount(voucher, subtotal);
        }

        // Tính tổng tiền cuối cùng
        BigDecimal totalPrice = subtotal.subtract(voucherDiscount);
        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
            totalPrice = BigDecimal.ZERO;
        }

        // Luồng sẽ phân nhánh sau dựa trên order type:
        // - COD: PENDING → CONFIRMED (gọi điện) → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
        // - ONLINE: PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
        OrderStatus orderStatus;
        if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderStatus = OrderStatus.PAYMENT_IN_PROGRESS;
        } else {
            orderStatus = OrderStatus.PENDING;
        }
        
        // Chuyển đổi paymentMethod (String) sang OrderType (enum)
        OrderType orderType;
        if ("COD".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.COD;
        } else if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.ONLINE;
        } else {
            throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ. Chỉ chấp nhận COD hoặc ONLINE.");
        }

        // Tạo Order
        Order order = Order.builder()
                .user(user)
                .orderDate(LocalDateTime.now())
                .totalPrice(totalPrice)
                .orderType(orderType)
                .status(orderStatus)
                .recipientName(request.getRecipientName())
                .shippingAddress(request.getShippingAddress())
                .shippingPhone(request.getShippingPhone())
                .voucher(voucher)
                .orderDetails(new ArrayList<>())
                .build();

        order = orderRepository.save(order);

        // Tạo OrderDetail cho từng sản phẩm và cập nhật stock
        for (CartItemDTO cartItem : cartItems) {
            Product product = productRepository.findById(cartItem.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại"));

            // Tạo OrderDetail
            OrderDetail orderDetail = OrderDetail.builder()
                    .order(order)
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .unitPrice(cartItem.getPrice())
                    .build();

            orderDetail = orderDetailRepository.save(orderDetail);
            order.getOrderDetails().add(orderDetail);

            // Cập nhật stockQuantity
            int newStockQuantity = product.getStockQuantity() - cartItem.getQuantity();
            product.setStockQuantity(newStockQuantity);
            productRepository.save(product);
        }

        // Tăng usageCount của voucher nếu có
        if (voucher != null) {
            voucher.setUsageCount(voucher.getUsageCount() + 1);
            // Kiểm tra nếu hết lượt sử dụng thì cập nhật status
            if (voucher.getUsageCount() >= voucher.getUsageLimit()) {
                voucher.setStatus(iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus.DEPLETED);
            }
            voucherRepository.save(voucher);
        }

        // Xóa cart khỏi database sau khi tạo đơn thành công
        cartService.clearCart(user);

        return order;
    }

    @Override
    @Transactional
    public Order createOrderFromProduct(User user, Long productId, int quantity, CheckoutRequest request) {
        // Validate product
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm không tồn tại");
        }

        Product product = productOpt.get();
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException("Sản phẩm không khả dụng");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }

        if (quantity > product.getStockQuantity()) {
            throw new IllegalArgumentException("Số lượng vượt quá tồn kho. Tồn kho hiện tại: " + product.getStockQuantity());
        }

        // Get current price
        Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
        if (priceOpt.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm chưa có giá");
        }

        BigDecimal unitPrice = priceOpt.get().getPrice();
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        Voucher voucher = null;

        // Validate và áp dụng voucher nếu có
        if (request.getVoucherCode() != null && !request.getVoucherCode().trim().isEmpty()) {
            voucher = voucherService.validateVoucher(request.getVoucherCode().trim(), subtotal);
            voucherDiscount = voucherService.calculateDiscount(voucher, subtotal);
        }

        // Tính tổng tiền cuối cùng
        BigDecimal totalPrice = subtotal.subtract(voucherDiscount);
        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
            totalPrice = BigDecimal.ZERO;
        }

        // Luồng sẽ phân nhánh sau dựa trên order type:
        // - COD: PENDING → CONFIRMED (gọi điện) → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
        // - ONLINE: PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
        OrderStatus orderStatus;
        if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderStatus = OrderStatus.PAYMENT_IN_PROGRESS;
        } else {
            orderStatus = OrderStatus.PENDING;
        }

        // Chuyển đổi paymentMethod (String) sang OrderType (enum)
        OrderType orderType;
        if ("COD".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.COD;
        } else if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.ONLINE;
        } else {
            throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ. Chỉ chấp nhận COD hoặc ONLINE.");
        }

        // Tạo Order
        Order order = Order.builder()
                .user(user)
                .orderDate(LocalDateTime.now())
                .totalPrice(totalPrice)
                .orderType(orderType)
                .status(orderStatus)
                .recipientName(request.getRecipientName())
                .shippingAddress(request.getShippingAddress())
                .shippingPhone(request.getShippingPhone())
                .voucher(voucher)
                .orderDetails(new ArrayList<>())
                .build();

        order = orderRepository.save(order);

        // Tạo OrderDetail
        OrderDetail orderDetail = OrderDetail.builder()
                .order(order)
                .product(product)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .build();

        orderDetail = orderDetailRepository.save(orderDetail);
        order.getOrderDetails().add(orderDetail);

        // Cập nhật stockQuantity
        int newStockQuantity = product.getStockQuantity() - quantity;
        product.setStockQuantity(newStockQuantity);
        productRepository.save(product);

        // Tăng usageCount của voucher nếu có
        if (voucher != null) {
            voucher.setUsageCount(voucher.getUsageCount() + 1);
            if (voucher.getUsageCount() >= voucher.getUsageLimit()) {
                voucher.setStatus(iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus.DEPLETED);
            }
            voucherRepository.save(voucher);
        }

        return order;
    }

    @Override
    @Transactional
    public Order createOrderFromConfig(User user, Long configId, CheckoutRequest request) {
        // Get config from repository
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(configId);
        if (configOpt.isEmpty()) {
            throw new IllegalArgumentException("Cấu hình không tồn tại");
        }

        HotPCConfig config = configOpt.get();
        
        // Check if config is active
        if (config.getStatus() != ConfigStatus.ACTIVE) {
            throw new IllegalArgumentException("Cấu hình này hiện không khả dụng");
        }

        // Check if config has details
        if (config.getConfigDetails() == null || config.getConfigDetails().isEmpty()) {
            throw new IllegalArgumentException("Cấu hình này chưa có linh kiện nào");
        }

        // Validate và tính tổng tiền cho từng sản phẩm
        BigDecimal subtotal = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();
        int validProductCount = 0;

        for (HotPCConfigDetail detail : config.getConfigDetails()) {
            Product product = detail.getProduct();
            if (product == null) {
                continue;
            }

            // Validate product
            if (product.getStatus() != ProductStatus.ACTIVE) {
                errors.add(product.getProductName() + ": Sản phẩm không khả dụng");
                continue;
            }

            if (product.getStockQuantity() < 1) {
                errors.add(product.getProductName() + ": Hết hàng");
                continue;
            }

            // Get current price
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                errors.add(product.getProductName() + ": Sản phẩm chưa có giá");
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();
            subtotal = subtotal.add(unitPrice);
            validProductCount++;
        }

        // If no valid products, throw error
        if (validProductCount == 0) {
            String errorMessage = "Không thể tạo đơn hàng. ";
            if (!errors.isEmpty()) {
                errorMessage += String.join("; ", errors);
            }
            throw new IllegalArgumentException(errorMessage);
        }

        // Validate và áp dụng voucher nếu có
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        Voucher voucher = null;
        if (request.getVoucherCode() != null && !request.getVoucherCode().trim().isEmpty()) {
            voucher = voucherService.validateVoucher(request.getVoucherCode().trim(), subtotal);
            voucherDiscount = voucherService.calculateDiscount(voucher, subtotal);
        }

        // Tính tổng tiền cuối cùng
        BigDecimal totalPrice = subtotal.subtract(voucherDiscount);
        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
            totalPrice = BigDecimal.ZERO;
        }

        // Luồng sẽ phân nhánh sau dựa trên order type:
        // - COD: PENDING → CONFIRMED (gọi điện) → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
        // - ONLINE: PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
        OrderStatus orderStatus;
        if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderStatus = OrderStatus.PAYMENT_IN_PROGRESS;
        } else {
            orderStatus = OrderStatus.PENDING;
        }

        // Chuyển đổi paymentMethod (String) sang OrderType (enum)
        OrderType orderType;
        if ("COD".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.COD;
        } else if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.ONLINE;
        } else {
            throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ. Chỉ chấp nhận COD hoặc ONLINE.");
        }

        // Tạo Order
        Order order = Order.builder()
                .user(user)
                .orderDate(LocalDateTime.now())
                .totalPrice(totalPrice)
                .orderType(orderType)
                .status(orderStatus)
                .recipientName(request.getRecipientName())
                .shippingAddress(request.getShippingAddress())
                .shippingPhone(request.getShippingPhone())
                .voucher(voucher)
                .orderDetails(new ArrayList<>())
                .build();

        order = orderRepository.save(order);

        // Tạo OrderDetail cho từng sản phẩm và cập nhật stock
        for (HotPCConfigDetail detail : config.getConfigDetails()) {
            Product product = detail.getProduct();
            if (product == null) {
                continue;
            }

            // Skip invalid products (already validated above)
            if (product.getStatus() != ProductStatus.ACTIVE || product.getStockQuantity() < 1) {
                continue;
            }

            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();

            // Tạo OrderDetail
            OrderDetail orderDetail = OrderDetail.builder()
                    .order(order)
                    .product(product)
                    .quantity(1)
                    .unitPrice(unitPrice)
                    .build();

            orderDetail = orderDetailRepository.save(orderDetail);
            order.getOrderDetails().add(orderDetail);

            // Cập nhật stockQuantity
            int newStockQuantity = product.getStockQuantity() - 1;
            product.setStockQuantity(newStockQuantity);
            productRepository.save(product);
        }

        // Tăng usageCount của voucher nếu có
        if (voucher != null) {
            voucher.setUsageCount(voucher.getUsageCount() + 1);
            if (voucher.getUsageCount() >= voucher.getUsageLimit()) {
                voucher.setStatus(iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus.DEPLETED);
            }
            voucherRepository.save(voucher);
        }

        // If some products failed, add warning but still return order
        if (!errors.isEmpty()) {
            // Log errors but don't fail the order
            System.err.println("Some products could not be added to order: " + String.join("; ", errors));
        }

        return order;
    }

    @Override
    @Transactional
    public Order createOrderFromProductIds(User user, List<Long> productIds, CheckoutRequest request) {
        if (productIds == null || productIds.isEmpty()) {
            throw new IllegalArgumentException("Danh sách sản phẩm không được để trống");
        }

        // Validate và tính tổng tiền cho từng sản phẩm
        BigDecimal subtotal = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();
        int validProductCount = 0;
        List<Product> validProducts = new ArrayList<>();

        for (Long productId : productIds) {
            Optional<Product> productOpt = productRepository.findById(productId);
            if (productOpt.isEmpty()) {
                errors.add("Sản phẩm ID " + productId + ": Không tồn tại");
                continue;
            }

            Product product = productOpt.get();

            // Validate product
            if (product.getStatus() != ProductStatus.ACTIVE) {
                errors.add(product.getProductName() + ": Sản phẩm không khả dụng");
                continue;
            }

            if (product.getStockQuantity() < 1) {
                errors.add(product.getProductName() + ": Hết hàng");
                continue;
            }

            // Get current price
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                errors.add(product.getProductName() + ": Sản phẩm chưa có giá");
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();
            subtotal = subtotal.add(unitPrice);
            validProductCount++;
            validProducts.add(product);
        }

        // If no valid products, throw error
        if (validProductCount == 0) {
            String errorMessage = "Không thể tạo đơn hàng. ";
            if (!errors.isEmpty()) {
                errorMessage += String.join("; ", errors);
            }
            throw new IllegalArgumentException(errorMessage);
        }

        // Validate và áp dụng voucher nếu có
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        Voucher voucher = null;
        if (request.getVoucherCode() != null && !request.getVoucherCode().trim().isEmpty()) {
            voucher = voucherService.validateVoucher(request.getVoucherCode().trim(), subtotal);
            voucherDiscount = voucherService.calculateDiscount(voucher, subtotal);
        }

        // Tính tổng tiền cuối cùng
        BigDecimal totalPrice = subtotal.subtract(voucherDiscount);
        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
            totalPrice = BigDecimal.ZERO;
        }

        // Luồng sẽ phân nhánh sau dựa trên order type:
        // - COD: PENDING → CONFIRMED (gọi điện) → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
        // - ONLINE: PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
        OrderStatus orderStatus;
        if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderStatus = OrderStatus.PAYMENT_IN_PROGRESS;
        } else {
            orderStatus = OrderStatus.PENDING;
        }

        // Chuyển đổi paymentMethod (String) sang OrderType (enum)
        OrderType orderType;
        if ("COD".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.COD;
        } else if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.ONLINE;
        } else {
            throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ. Chỉ chấp nhận COD hoặc ONLINE.");
        }

        // Tạo Order
        Order order = Order.builder()
                .user(user)
                .orderDate(LocalDateTime.now())
                .totalPrice(totalPrice)
                .orderType(orderType)
                .status(orderStatus)
                .recipientName(request.getRecipientName())
                .shippingAddress(request.getShippingAddress())
                .shippingPhone(request.getShippingPhone())
                .voucher(voucher)
                .orderDetails(new ArrayList<>())
                .build();

        order = orderRepository.save(order);

        // Tạo OrderDetail cho từng sản phẩm và cập nhật stock
        for (Product product : validProducts) {
            // Skip invalid products (already validated above)
            if (product.getStatus() != ProductStatus.ACTIVE || product.getStockQuantity() < 1) {
                continue;
            }

            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();

            // Tạo OrderDetail
            OrderDetail orderDetail = OrderDetail.builder()
                    .order(order)
                    .product(product)
                    .quantity(1)
                    .unitPrice(unitPrice)
                    .build();

            orderDetail = orderDetailRepository.save(orderDetail);
            order.getOrderDetails().add(orderDetail);

            // Cập nhật stockQuantity
            int newStockQuantity = product.getStockQuantity() - 1;
            product.setStockQuantity(newStockQuantity);
            productRepository.save(product);
        }

        return order;
    }

    @Override
    @Transactional
    public Order createOrderForGuest(GuestOrderRequest request) {
        // Validate items
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Đơn hàng phải có ít nhất một sản phẩm");
        }

        // Tìm hoặc tạo guest user
        // Xử lý fullName và email: nếu null hoặc empty, dùng giá trị mặc định
        String fullName = (request.getFullName() != null && !request.getFullName().trim().isEmpty()) 
                ? request.getFullName() 
                : request.getPhoneNumber();
        String email = (request.getEmail() != null && !request.getEmail().trim().isEmpty()) 
                ? request.getEmail() 
                : (request.getPhoneNumber() + "@email.com");

        // Tìm hoặc tạo guest user, lưu địa chỉ vào user
        User guestUser = userService.findOrCreateGuestUser(
                request.getPhoneNumber(),
                fullName,
                email,
                request.getShippingAddress()
        );

        // Validate và tính tổng tiền cho từng sản phẩm
        BigDecimal subtotal = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();

        for (GuestOrderRequest.GuestOrderItem item : request.getItems()) {
            Optional<Product> productOpt = productRepository.findById(item.getProductId());
            if (productOpt.isEmpty()) {
                errors.add("Sản phẩm ID " + item.getProductId() + " không tồn tại");
                continue;
            }

            Product product = productOpt.get();
            if (product.getStatus() != ProductStatus.ACTIVE) {
                errors.add(product.getProductName() + ": Sản phẩm không khả dụng");
                continue;
            }

            if (item.getQuantity() <= 0) {
                errors.add(product.getProductName() + ": Số lượng phải lớn hơn 0");
                continue;
            }

            if (item.getQuantity() > product.getStockQuantity()) {
                errors.add(product.getProductName() + ": Số lượng vượt quá tồn kho. Tồn kho hiện tại: " + product.getStockQuantity());
                continue;
            }

            // Get current price
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                errors.add(product.getProductName() + ": Sản phẩm chưa có giá");
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();
            BigDecimal itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
            subtotal = subtotal.add(itemSubtotal);
        }

        // Nếu có lỗi validation, throw exception
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("Lỗi validation: " + String.join("; ", errors));
        }

        // Validate và áp dụng voucher nếu có
        BigDecimal voucherDiscount = BigDecimal.ZERO;
        Voucher voucher = null;
        if (request.getVoucherCode() != null && !request.getVoucherCode().trim().isEmpty()) {
            voucher = voucherService.validateVoucher(request.getVoucherCode().trim(), subtotal);
            voucherDiscount = voucherService.calculateDiscount(voucher, subtotal);
        }

        // Tính tổng tiền cuối cùng
        BigDecimal totalPrice = subtotal.subtract(voucherDiscount);
        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
            totalPrice = BigDecimal.ZERO;
        }

        // Luồng sẽ phân nhánh sau dựa trên order type:
        // - COD: PENDING → CONFIRMED (gọi điện) → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
        // - ONLINE: PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
        OrderStatus orderStatus;
        if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderStatus = OrderStatus.PAYMENT_IN_PROGRESS;
        } else {
            orderStatus = OrderStatus.PENDING;
        }

        // Chuyển đổi paymentMethod (String) sang OrderType (enum)
        OrderType orderType;
        if ("COD".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.COD;
        } else if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
            orderType = OrderType.ONLINE;
        } else {
            throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ. Chỉ chấp nhận COD hoặc ONLINE.");
        }

        // Tạo Order
        Order order = Order.builder()
                .user(guestUser)
                .orderDate(LocalDateTime.now())
                .totalPrice(totalPrice)
                .orderType(orderType)
                .status(orderStatus)
                .recipientName(request.getRecipientName())
                .shippingAddress(request.getShippingAddress())
                .shippingPhone(request.getShippingPhone())
                .voucher(voucher)
                .orderDetails(new ArrayList<>())
                .build();

        order = orderRepository.save(order);

        // Tạo OrderDetail cho từng sản phẩm và cập nhật stock
        for (GuestOrderRequest.GuestOrderItem item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại"));

            // Skip invalid products (already validated above)
            if (product.getStatus() != ProductStatus.ACTIVE || product.getStockQuantity() < item.getQuantity()) {
                continue;
            }

            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();

            // Tạo OrderDetail
            OrderDetail orderDetail = OrderDetail.builder()
                    .order(order)
                    .product(product)
                    .quantity(item.getQuantity())
                    .unitPrice(unitPrice)
                    .build();

            orderDetail = orderDetailRepository.save(orderDetail);
            order.getOrderDetails().add(orderDetail);

            // Cập nhật stockQuantity
            int newStockQuantity = product.getStockQuantity() - item.getQuantity();
            product.setStockQuantity(newStockQuantity);
            productRepository.save(product);
        }

        // Tăng usageCount của voucher nếu có
        if (voucher != null) {
            voucher.setUsageCount(voucher.getUsageCount() + 1);
            if (voucher.getUsageCount() >= voucher.getUsageLimit()) {
                voucher.setStatus(iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus.DEPLETED);
            }
            voucherRepository.save(voucher);
        }

        return order;
    }
}