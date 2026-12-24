package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.GuestOrderRequest;
import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CloudinaryService;
import iuh.fit.nhom1.n1_18ctt_be.services.OrderService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Slf4j
@Controller
@RequestMapping("/employee/orders")
@RequiredArgsConstructor
public class EmployeeOrderController {

    private final OrderRepository orderRepository;
    private final CloudinaryService cloudinaryService;
    private final OrderService orderService;
    private final ProductService productService;

    /**
     * READ: Hiển thị danh sách đơn hàng cho nhân viên với filter và pagination.
     * Mặc định chỉ hiển thị các đơn chưa COMPLETED và chưa CANCELLED.
     */
    @GetMapping
    public String listOrders(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "status", required = false) OrderStatus status,
            @RequestParam(value = "orderType", required = false) OrderType orderType,
            @RequestParam(value = "nameSearch", required = false) String nameSearch,
            Model model) {

        page = Math.max(1, page);
        size = Math.max(1, size);

        boolean hasFilters = startDate != null || endDate != null || minPrice != null ||
                maxPrice != null || status != null || orderType != null ||
                (nameSearch != null && !nameSearch.trim().isEmpty());

        List<Order> filteredOrders;
        if (hasFilters) {
            String trimmedNameSearch = (nameSearch != null && !nameSearch.trim().isEmpty()) ? nameSearch.trim() : null;
            filteredOrders = orderRepository.findOrdersWithFilters(
                    startDate, endDate, minPrice, maxPrice, status, orderType, trimmedNameSearch
            );
        } else {
            filteredOrders = orderRepository.findAllWithRelations();
        }

        // Giữ nguyên business rule: ẩn các trạng thái không phục vụ tác nghiệp tại màn hình nhân viên
        filteredOrders = filteredOrders.stream()
                .filter(order -> order.getStatus() != OrderStatus.COMPLETED
                        && order.getStatus() != OrderStatus.CANCELLED
                        && order.getStatus() != OrderStatus.PAYMENT_IN_PROGRESS
                        && order.getStatus() != OrderStatus.EXPIRED
                        && order.getStatus() != OrderStatus.FAILED
                        && order.getStatus() != OrderStatus.CONFIRMED_COMPLETION)
                .collect(Collectors.toList());

        // Sắp xếp giảm dần theo orderId để đồng bộ với admin
        filteredOrders.sort((o1, o2) -> Long.compare(o2.getOrderId(), o1.getOrderId()));

        // Tạo pagination thủ công
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("orderId").descending());
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filteredOrders.size());
        List<Order> pageContent = start <= end ? filteredOrders.subList(start, end) : List.of();
        Page<Order> ordersPage = new PageImpl<>(pageContent, pageable, filteredOrders.size());

        // Chỉ hiển thị các trạng thái đang dùng trong danh sách (ẩn COMPLETED/CANCELLED/PAYMENT_IN_PROGRESS/EXPIRED/FAILED)
        List<OrderStatus> visibleStatuses = Arrays.stream(OrderStatus.values())
                .filter(s -> s != OrderStatus.COMPLETED
                        && s != OrderStatus.CANCELLED
                        && s != OrderStatus.PAYMENT_IN_PROGRESS
                        && s != OrderStatus.EXPIRED
                        && s != OrderStatus.FAILED)
                .collect(Collectors.toList());

        model.addAttribute("ordersPage", ordersPage);
        model.addAttribute("orderStatuses", visibleStatuses);
        model.addAttribute("orderTypes", OrderType.values());

        // Giữ lại giá trị filter
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedOrderType", orderType);
        model.addAttribute("nameSearch", nameSearch);

        int totalPages = ordersPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }

        return "employee/orders/list";
    }

    /**
     * READ: Hiển thị chi tiết đơn hàng
     */
    @GetMapping("/{id}")
    public String viewOrderDetail(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Order> orderOpt = orderRepository.findByIdWithRelations(id);
        
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            
            model.addAttribute("order", order);
            model.addAttribute("pageTitle", "Chi tiết Đơn hàng #" + order.getOrderId());
            
            // Xác định hành động có thể thực hiện dựa trên trạng thái hiện tại
            OrderStatus currentStatus = order.getStatus();
            OrderStatus nextStatus = getNextStatus(currentStatus, order.getOrderType());
            
            // Cho phép xem đơn hàng đã hoàn thành/hủy nhưng không cho phép thực hiện hành động
            model.addAttribute("canAdvance", canAdvanceStatus(currentStatus) && nextStatus != null);
            model.addAttribute("canCancel", canCancelOrder(currentStatus));
            model.addAttribute("nextStatus", nextStatus);
            model.addAttribute("requiresProof", requiresProofForNextStatus(currentStatus));
            model.addAttribute("actionDisplayName", getActionDisplayName(currentStatus));
            model.addAttribute("currentStageName", getCurrentStageName(currentStatus));
            model.addAttribute("orderStatuses", OrderStatus.values());
            model.addAttribute("orderTypes", OrderType.values());
            
            return "employee/orders/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng với ID: " + id);
            return "redirect:/employee/orders";
        }
    }

    /**
     * UPDATE: Kích hoạt chuyển đổi trạng thái (Advance Trigger)
     * Nhân viên không thể trực tiếp đặt trạng thái, mà chỉ kích hoạt luồng nghiệp vụ
     */
    @Transactional
    @PostMapping("/{id}/advance")
    public String advanceOrderStatus(@PathVariable("id") Long id,
                                     @RequestParam(value = "proofFile", required = false) MultipartFile proofFile,
                                     RedirectAttributes redirectAttributes) {
        Optional<Order> orderOpt = orderRepository.findByIdWithRelations(id);
        
        if (orderOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng với ID: " + id);
            return "redirect:/employee/orders";
        }
        
        Order order = orderOpt.get();
        OrderStatus currentStatus = order.getStatus();
        
        // Validation: Không cho phép xử lý đơn đã hoàn thành hoặc đã hủy
        if (currentStatus == OrderStatus.COMPLETED || currentStatus == OrderStatus.CANCELLED) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Không thể xử lý đơn hàng đã hoàn thành hoặc đã hủy!");
            return "redirect:/employee/orders/" + id;
        }
        
        // Xác định trạng thái tiếp theo
        OrderStatus nextStatus = getNextStatus(currentStatus, order.getOrderType());
        if (nextStatus == null) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Không thể chuyển đổi trạng thái từ trạng thái hiện tại!");
            return "redirect:/employee/orders/" + id;
        }
        
        // Kiểm tra yêu cầu upload minh chứng
        boolean requiresProof = requiresProofForNextStatus(currentStatus);
        if (requiresProof) {
            if (proofFile == null || proofFile.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "Vui lòng upload hình ảnh minh chứng bắt buộc!");
                return "redirect:/employee/orders/" + id;
            }
        }
        
        // Validate file type nếu có file
        if (proofFile != null && !proofFile.isEmpty()) {
            String contentType = proofFile.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "File phải là hình ảnh (JPG, PNG, etc.)!");
                return "redirect:/employee/orders/" + id;
            }
        }
        
        try {
            // Upload và lưu minh chứng nếu có
            if (proofFile != null && !proofFile.isEmpty()) {
                String imageUrl = cloudinaryService.uploadImage(proofFile);
                
                // Lưu URL vào trường tương ứng dựa trên trạng thái hiện tại
                // Minh chứng là bằng chứng để hoàn thành giai đoạn hiện tại
                switch (currentStatus) {
                    case PACKING_READY:
                        // Minh chứng đóng gói - bằng chứng hoàn thành giai đoạn đóng gói
                        order.setPackingProofUrl(imageUrl);
                        break;
                    case OUT_FOR_DELIVERY:
                        // Minh chứng giao hàng - bằng chứng hoàn thành giai đoạn giao hàng
                        order.setDeliveryProofUrl(imageUrl);
                        break;
                    case PAID:
                        // Minh chứng thanh toán - bằng chứng hoàn thành giai đoạn thanh toán
                        order.setPaymentProofUrl(imageUrl);
                        break;
                    default:
                        break;
                }
            }
            
            // Cập nhật trạng thái
            order.setStatus(nextStatus);
            orderRepository.save(order);
            
            log.info("Chuyển đổi trạng thái đơn hàng ID: {} từ {} sang {}", id, currentStatus, nextStatus);
            redirectAttributes.addFlashAttribute("successMessage", 
                "Chuyển đổi trạng thái đơn hàng thành công!");
            
        } catch (Exception e) {
            log.error("Lỗi khi chuyển đổi trạng thái đơn hàng ID: {}", id, e);
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Lỗi khi chuyển đổi trạng thái: " + e.getMessage());
            return "redirect:/employee/orders/" + id;
        }
        
        return "redirect:/employee/orders/" + id;
    }

    /**
     * UPDATE: Hủy đơn hàng (Cancellation)
     * Có thể hủy từ bất kỳ trạng thái nào trước COMPLETED
     */
    @Transactional
    @PostMapping("/{id}/cancel")
    public String cancelOrder(@PathVariable("id") Long id,
                              RedirectAttributes redirectAttributes) {
        Optional<Order> orderOpt = orderRepository.findById(id);
        
        if (orderOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng với ID: " + id);
            return "redirect:/employee/orders";
        }
        
        Order order = orderOpt.get();
        OrderStatus currentStatus = order.getStatus();
        
        // Validation: Không cho phép hủy đơn đã hoàn thành hoặc đã hủy
        if (currentStatus == OrderStatus.COMPLETED) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Không thể hủy đơn hàng đã hoàn thành!");
            return "redirect:/employee/orders/" + id;
        }
        
        if (currentStatus == OrderStatus.CANCELLED) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Đơn hàng đã được hủy trước đó!");
            return "redirect:/employee/orders/" + id;
        }
        
        try {
            order.setStatus(OrderStatus.CANCELLED);
            orderRepository.save(order);
            
            log.info("Hủy đơn hàng ID: {} từ trạng thái {}", id, currentStatus);
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn hàng thành công!");
            
        } catch (Exception e) {
            log.error("Lỗi khi hủy đơn hàng ID: {}", id, e);
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Lỗi khi hủy đơn hàng: " + e.getMessage());
            return "redirect:/employee/orders/" + id;
        }
        
        return "redirect:/employee/orders/" + id;
    }

    /**
     * Xác định trạng thái tiếp theo dựa trên trạng thái hiện tại và loại đơn hàng
     */
    private OrderStatus getNextStatus(OrderStatus currentStatus, OrderType orderType) {
        if (orderType == OrderType.COD) {
            return switch (currentStatus) {
                case PENDING -> OrderStatus.CONFIRMED;
                case CONFIRMED -> OrderStatus.PACKING_READY;
                case PACKING_READY -> OrderStatus.OUT_FOR_DELIVERY;
                case OUT_FOR_DELIVERY -> OrderStatus.PAID;
                case PAID -> OrderStatus.CONFIRMED_COMPLETION;
                default -> null;
            };
        } else {
            // Luồng ONLINE (tương lai)
            return switch (currentStatus) {
                case PENDING -> OrderStatus.PAID; // Giả định đã thanh toán online
                case PAID -> OrderStatus.PACKING_READY;
                case PACKING_READY -> OrderStatus.OUT_FOR_DELIVERY;
                case OUT_FOR_DELIVERY -> OrderStatus.COMPLETED;
                default -> null;
            };
        }
    }

    /**
     * Kiểm tra xem có thể chuyển đổi trạng thái không
     */
    private boolean canAdvanceStatus(OrderStatus currentStatus) {
        return currentStatus != OrderStatus.COMPLETED 
                && currentStatus != OrderStatus.CANCELLED
                && currentStatus != OrderStatus.FAILED
                && currentStatus != OrderStatus.EXPIRED;
    }

    /**
     * Kiểm tra xem có thể hủy đơn hàng không
     */
    private boolean canCancelOrder(OrderStatus currentStatus) {
        return currentStatus != OrderStatus.COMPLETED 
                && currentStatus != OrderStatus.CANCELLED;
    }

    /**
     * Kiểm tra xem trạng thái tiếp theo có yêu cầu upload minh chứng bắt buộc không
     * PACKING_READY, OUT_FOR_DELIVERY, PAID: bắt buộc upload ảnh
     */
    private boolean requiresProofForNextStatus(OrderStatus currentStatus) {
        return currentStatus == OrderStatus.PACKING_READY 
                || currentStatus == OrderStatus.OUT_FOR_DELIVERY 
                || currentStatus == OrderStatus.PAID;
    }

    /**
     * Lấy tên hiển thị của hành động dựa trên trạng thái hiện tại
     */
    private String getActionDisplayName(OrderStatus currentStatus) {
        return switch (currentStatus) {
            case PENDING -> "Xác nhận đơn hàng";
            case CONFIRMED -> "Bắt đầu đóng gói";
            case PACKING_READY -> "Giao cho ĐVVC";
            case OUT_FOR_DELIVERY -> "Xác nhận Thanh toán (PAID)";
            case PAID -> "Xác nhận hoàn thành";
            default -> "Chuyển đổi trạng thái";
        };
    }

    /**
     * Lấy tên giai đoạn hiện tại
     */
    private String getCurrentStageName(OrderStatus currentStatus) {
        return switch (currentStatus) {
            case PENDING -> "Chờ xử lý";
            case CONFIRMED -> "Đã xác nhận";
            case PACKING_READY -> "Xác nhận đóng gói";
            case OUT_FOR_DELIVERY -> "Xác nhận giao hàng";
            case PAID -> "Xác nhận thanh toán";
            case CONFIRMED_COMPLETION -> "Xác nhận hoàn thành";
            case COMPLETED -> "Hoàn thành";
            case CANCELLED -> "Đã hủy";
            default -> "Không xác định";
        };
    }

    /**
     * GET: Hiển thị form tạo đơn hàng cho guest
     */
    @GetMapping("/create-guest")
    public String showCreateGuestOrderForm(Model model) {
        // Lấy danh sách sản phẩm active
        // Chỉ đưa các trường form cần: entity Product có quan hệ vòng nên không chuyển sang JSON được
        model.addAttribute("products", productService.findActiveProducts().stream()
                .map(p -> Map.of("productId", p.getProductId(), "productName", p.getProductName(), "stockQuantity", p.getStockQuantity()))
                .toList());
        model.addAttribute("guestOrderRequest", new GuestOrderRequest());
        return "employee/orders/create-guest";
    }

    /**
     * POST: Tạo đơn hàng cho guest
     */
    @Transactional
    @PostMapping("/create-guest")
    public String createGuestOrder(@ModelAttribute("guestOrderRequest") GuestOrderRequest request,
                                    RedirectAttributes redirectAttributes) {
        try {
            Order order = orderService.createOrderForGuest(request);
            redirectAttributes.addFlashAttribute("successMessage", 
                "Tạo đơn hàng thành công! Đơn hàng #" + order.getOrderId());
            return "redirect:/employee/orders/" + order.getOrderId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/employee/orders/create-guest";
        } catch (Exception e) {
            log.error("Lỗi khi tạo đơn hàng guest", e);
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Lỗi khi tạo đơn hàng: " + e.getMessage());
            return "redirect:/employee/orders/create-guest";
        }
    }
}
