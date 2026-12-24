package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.GuestOrderRequest;
import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.OrderService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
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
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final ProductService productService;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * READ: Hiển thị danh sách tất cả orders với filter và pagination
     */
    @GetMapping
    public String listOrders(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "status", required = false) OrderStatus status,
            @RequestParam(value = "orderType", required = false) OrderType orderType,
            @RequestParam(value = "nameSearch", required = false) String nameSearch,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("orderId").descending());
        
        Page<Order> ordersPage;
        
        // Kiểm tra nếu có bất kỳ filter nào được áp dụng
        boolean hasFilters = startDate != null || endDate != null || minPrice != null || 
                           maxPrice != null || status != null || orderType != null || 
                           (nameSearch != null && !nameSearch.trim().isEmpty());
        
        if (hasFilters) {
            // Sử dụng filter method với pagination
            String nameSearchTrimmed = (nameSearch != null && !nameSearch.trim().isEmpty()) ? nameSearch.trim() : null;
            ordersPage = orderRepository.findOrdersWithFiltersPageable(
                    startDate, endDate, minPrice, maxPrice, status, orderType, nameSearchTrimmed, pageable
            );
        } else {
            // Không có filter, lấy tất cả với pagination
            ordersPage = orderRepository.findAllByOrderByOrderIdDesc(pageable);
        }
        
        // Thêm các attributes cho view
        model.addAttribute("ordersPage", ordersPage);
        model.addAttribute("orderStatuses", OrderStatus.values());
        model.addAttribute("orderTypes", OrderType.values());
        
        // Giữ lại giá trị filter để hiển thị lại trong form
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedOrderType", orderType);
        model.addAttribute("nameSearch", nameSearch);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = ordersPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/orders/list";
    }

    /**
     * READ: Hiển thị chi tiết order
     */
    @GetMapping("/{id}")
    public String viewOrderDetail(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Order> orderOpt = orderRepository.findByIdWithRelations(id);
        
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            model.addAttribute("order", order);
            model.addAttribute("pageTitle", "Chi tiết Đơn hàng #" + order.getOrderId());
            model.addAttribute("isEditMode", false);
            
            // Lấy danh sách trạng thái hợp lệ theo orderType
            List<OrderStatus> availableStatuses = getAvailableStatusesForOrderType(order.getOrderType());
            model.addAttribute("availableStatuses", availableStatuses);
            model.addAttribute("orderStatuses", OrderStatus.values());
            model.addAttribute("orderTypes", OrderType.values());
            
            return "admin/orders/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng với ID: " + id);
            return "redirect:/admin/orders";
        }
    }

    /**
     * UPDATE: Cập nhật trạng thái đơn hàng
     * 
     * Luồng COD: PENDING → CONFIRMED → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
     * Có thể hủy từ bất kỳ trạng thái nào (trừ COMPLETED, CANCELLED) → CANCELLED
     * COMPLETED và CANCELLED: Trạng thái cuối cùng, không thể thay đổi
     */
    @Transactional
    @PostMapping("/update-status/{id}")
    public String updateOrderStatus(@PathVariable("id") Long id,
                                     @RequestParam("status") OrderStatus newStatus,
                                     RedirectAttributes redirectAttributes) {
        Optional<Order> orderOpt = orderRepository.findById(id);
        
        if (orderOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng với ID: " + id);
            return "redirect:/admin/orders/" + id;
        }
        
        Order order = orderOpt.get();
        OrderStatus oldStatus = order.getStatus();
        
        log.info("Cập nhật trạng thái đơn hàng ID: {} từ {} sang {}", id, oldStatus, newStatus);
        
        try {
            // Validation: Không cho phép chuyển từ COMPLETED hoặc CANCELLED sang trạng thái khác
            if (oldStatus == OrderStatus.COMPLETED || oldStatus == OrderStatus.CANCELLED) {
                log.warn("Không thể thay đổi trạng thái từ {} (trạng thái cuối cùng)", oldStatus);
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "Không thể thay đổi trạng thái đơn hàng đã hoàn thành hoặc đã hủy!");
                return "redirect:/admin/orders/" + id;
            }
            
            // Validation: Không cho phép chuyển sang COMPLETED hoặc CANCELLED nếu đã ở trạng thái đó
            if (newStatus == oldStatus) {
                log.info("Trạng thái không thay đổi, bỏ qua cập nhật");
                redirectAttributes.addFlashAttribute("infoMessage", "Trạng thái đơn hàng không thay đổi");
                return "redirect:/admin/orders/" + id;
            }
            
            // Validation: Cho phép hủy từ bất kỳ trạng thái nào (trừ COMPLETED, CANCELLED đã check ở trên)
            if (newStatus == OrderStatus.CANCELLED) {
                log.info("Hủy đơn hàng ID: {} từ trạng thái {}", id, oldStatus);
                order.setStatus(newStatus);
                orderRepository.save(order);
                redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn hàng thành công!");
                return "redirect:/admin/orders/" + id;
            }
            
            // Validation: Không cho phép chuyển sang COMPLETED nếu chưa ở CONFIRMED_COMPLETION
            if (newStatus == OrderStatus.COMPLETED && oldStatus != OrderStatus.CONFIRMED_COMPLETION) {
                log.warn("Không thể chuyển sang COMPLETED từ trạng thái {}", oldStatus);
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "Chỉ có thể hoàn thành đơn hàng sau khi nhân viên đã xác nhận hoàn thành (CONFIRMED_COMPLETION)!");
                return "redirect:/admin/orders/" + id;
            }
            
            // Validation: Kiểm tra trạng thái mới có trong danh sách hợp lệ của OrderType không
            List<OrderStatus> availableStatuses = getAvailableStatusesForOrderType(order.getOrderType());
            if (!availableStatuses.contains(newStatus)) {
                log.warn("Trạng thái {} không hợp lệ cho đơn hàng loại {}", newStatus, order.getOrderType());
                redirectAttributes.addFlashAttribute("errorMessage", 
                    String.format("Trạng thái '%s' không hợp lệ cho đơn hàng loại %s.", 
                        getStatusDisplayName(newStatus), order.getOrderType()));
                return "redirect:/admin/orders/" + id;
            }
            
            // Validation luồng theo OrderType: Kiểm tra chuyển trạng thái hợp lệ
            boolean isValidTransition = false;
            
            if (order.getOrderType() == OrderType.COD) {
                // Luồng COD: PENDING → CONFIRMED → PACKING_READY → OUT_FOR_DELIVERY → PAID → CONFIRMED_COMPLETION → COMPLETED
                switch (oldStatus) {
                    case PENDING:
                        isValidTransition = (newStatus == OrderStatus.CONFIRMED);
                        break;
                    case CONFIRMED:
                        isValidTransition = (newStatus == OrderStatus.PACKING_READY);
                        break;
                    case PACKING_READY:
                        isValidTransition = (newStatus == OrderStatus.OUT_FOR_DELIVERY);
                        break;
                    case OUT_FOR_DELIVERY:
                        isValidTransition = (newStatus == OrderStatus.PAID);
                        break;
                    case PAID:
                        isValidTransition = (newStatus == OrderStatus.CONFIRMED_COMPLETION);
                        break;
                    case CONFIRMED_COMPLETION:
                        isValidTransition = (newStatus == OrderStatus.COMPLETED);
                        break;
                    default:
                        isValidTransition = false;
                        break;
                }
            } else if (order.getOrderType() == OrderType.ONLINE) {
                // Luồng ONLINE: PENDING → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
                // PAYMENT_IN_PROGRESS, FAILED, EXPIRED được xử lý tự động bởi PayOS, không cho admin chọn
                switch (oldStatus) {
                    case PENDING:
                        // PENDING có thể chuyển sang PAID (sau khi PayOS xác nhận), CANCELLED
                        isValidTransition = (newStatus == OrderStatus.PAID);
                        break;
                    case PAID:
                        isValidTransition = (newStatus == OrderStatus.PACKING_READY);
                        break;
                    case PACKING_READY:
                        isValidTransition = (newStatus == OrderStatus.OUT_FOR_DELIVERY);
                        break;
                    case OUT_FOR_DELIVERY:
                        isValidTransition = (newStatus == OrderStatus.COMPLETED);
                        break;
                    default:
                        isValidTransition = false;
                        break;
                }
            }
            
            if (!isValidTransition) {
                log.warn("Chuyển trạng thái không hợp lệ: từ {} sang {}", oldStatus, newStatus);
                redirectAttributes.addFlashAttribute("errorMessage", 
                    String.format("Không thể chuyển từ trạng thái '%s' sang '%s'. Vui lòng kiểm tra luồng xử lý đơn hàng.", 
                        getStatusDisplayName(oldStatus), getStatusDisplayName(newStatus)));
                return "redirect:/admin/orders/" + id;
            }
            
            // Cập nhật trạng thái
            order.setStatus(newStatus);
            orderRepository.save(order);
            log.info("Cập nhật trạng thái đơn hàng thành công");
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật trạng thái đơn hàng thành công!");
            
        } catch (Exception e) {
            log.error("Lỗi khi cập nhật trạng thái đơn hàng ID: {}", id, e);
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
        }
        
        return "redirect:/admin/orders/" + id;
    }
    
    /**
     * Lấy danh sách trạng thái hợp lệ để hiển thị trong dropdown dựa trên OrderType
     * Các trạng thái được xử lý tự động (PAYMENT_IN_PROGRESS, FAILED, EXPIRED) sẽ không được hiển thị
     */
    private List<OrderStatus> getAvailableStatusesForOrderType(OrderType orderType) {
        return switch (orderType) {
            case COD -> Arrays.asList(
                OrderStatus.PENDING,
                OrderStatus.CONFIRMED,
                OrderStatus.PACKING_READY,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.PAID,
                OrderStatus.CONFIRMED_COMPLETION,
                OrderStatus.COMPLETED,
                OrderStatus.CANCELLED
            );
            case ONLINE -> Arrays.asList(
                OrderStatus.PENDING,
                // PAYMENT_IN_PROGRESS, FAILED, EXPIRED không hiển thị vì được xử lý tự động bởi PayOS
                OrderStatus.PAID,
                OrderStatus.PACKING_READY,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.COMPLETED,
                OrderStatus.CANCELLED
                // CONFIRMED không hiển thị vì không có bước này trong luồng ONLINE
            );
        };
    }
    
    /**
     * Lấy tên hiển thị của trạng thái
     */
    private String getStatusDisplayName(OrderStatus status) {
        return switch (status) {
            case PENDING -> "Chờ xử lý";
            case PAYMENT_IN_PROGRESS -> "Đang thanh toán";
            case CONFIRMED -> "Đã xác nhận";
            case PACKING_READY -> "Đang đóng gói";
            case OUT_FOR_DELIVERY -> "Đang giao hàng";
            case PAID -> "Đã thanh toán";
            case CONFIRMED_COMPLETION -> "Xác nhận hoàn thành";
            case COMPLETED -> "Hoàn thành";
            case FAILED -> "Thanh toán thất bại";
            case CANCELLED -> "Đã hủy";
            case EXPIRED -> "Hết hạn";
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
        return "admin/orders/create-guest";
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
            return "redirect:/admin/orders/" + order.getOrderId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/orders/create-guest";
        } catch (Exception e) {
            log.error("Lỗi khi tạo đơn hàng guest", e);
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Lỗi khi tạo đơn hàng: " + e.getMessage());
            return "redirect:/admin/orders/create-guest";
        }
    }

    /**
     * UPDATE: Cập nhật trạng thái hàng loạt cho nhiều đơn hàng
     * 
     * Hỗ trợ các hành động:
     * - confirm: PENDING → CONFIRMED
     * - complete: CONFIRMED_COMPLETION → COMPLETED
     * - cancel: Bất kỳ trạng thái nào (trừ COMPLETED, CANCELLED) → CANCELLED
     */
    @Transactional
    @PostMapping("/bulk-update")
    public String bulkUpdateOrderStatus(
            @RequestParam("action") String action,
            @RequestParam("orderIds") String orderIdsStr,
            RedirectAttributes redirectAttributes) {
        
        if (orderIdsStr == null || orderIdsStr.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất một đơn hàng!");
            return "redirect:/admin/orders";
        }
        
        // Parse order IDs
        String[] orderIdStrings = orderIdsStr.split(",");
        List<Long> orderIds = new java.util.ArrayList<>();
        for (String idStr : orderIdStrings) {
            try {
                orderIds.add(Long.parseLong(idStr.trim()));
            } catch (NumberFormatException e) {
                log.warn("Bỏ qua ID không hợp lệ: {}", idStr);
            }
        }
        
        if (orderIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không có đơn hàng hợp lệ nào được chọn!");
            return "redirect:/admin/orders";
        }
        
        // Determine target status based on action
        OrderStatus targetStatus;
        String actionName;
        switch (action) {
            case "confirm":
                targetStatus = OrderStatus.CONFIRMED;
                actionName = "xác nhận";
                break;
            case "complete":
                targetStatus = OrderStatus.COMPLETED;
                actionName = "hoàn thành";
                break;
            case "cancel":
                targetStatus = OrderStatus.CANCELLED;
                actionName = "hủy";
                break;
            default:
                redirectAttributes.addFlashAttribute("errorMessage", "Hành động không hợp lệ!");
                return "redirect:/admin/orders";
        }
        
        log.info("Bắt đầu cập nhật hàng loạt: {} đơn hàng, hành động: {}", orderIds.size(), action);
        
        int successCount = 0;
        int failCount = 0;
        List<String> errorMessages = new java.util.ArrayList<>();
        
        for (Long orderId : orderIds) {
            try {
                Optional<Order> orderOpt = orderRepository.findById(orderId);
                
                if (orderOpt.isEmpty()) {
                    failCount++;
                    errorMessages.add("Đơn hàng #" + orderId + ": Không tìm thấy");
                    continue;
                }
                
                Order order = orderOpt.get();
                OrderStatus oldStatus = order.getStatus();
                
                // Validation: Không cho phép thay đổi từ COMPLETED hoặc CANCELLED
                if (oldStatus == OrderStatus.COMPLETED || oldStatus == OrderStatus.CANCELLED) {
                    failCount++;
                    errorMessages.add("Đơn hàng #" + orderId + ": Đã hoàn thành hoặc đã hủy, không thể thay đổi");
                    continue;
                }
                
                // Validation: Không cho phép chuyển sang trạng thái hiện tại
                if (targetStatus == oldStatus) {
                    failCount++;
                    errorMessages.add("Đơn hàng #" + orderId + ": Đã ở trạng thái này");
                    continue;
                }
                
                // Validation cho từng hành động
                if (action.equals("confirm")) {
                    // Chỉ cho phép xác nhận từ PENDING
                    if (oldStatus != OrderStatus.PENDING) {
                        failCount++;
                        errorMessages.add("Đơn hàng #" + orderId + ": Chỉ có thể xác nhận từ trạng thái 'Chờ xử lý'");
                        continue;
                    }
                } else if (action.equals("complete")) {
                    // Chỉ cho phép hoàn thành từ CONFIRMED_COMPLETION
                    if (oldStatus != OrderStatus.CONFIRMED_COMPLETION) {
                        failCount++;
                        errorMessages.add("Đơn hàng #" + orderId + ": Chỉ có thể hoàn thành từ trạng thái 'Xác nhận hoàn thành'");
                        continue;
                    }
                } else if (action.equals("cancel")) {
                    // Có thể hủy từ bất kỳ trạng thái nào (đã check COMPLETED và CANCELLED ở trên)
                    // Không cần validation thêm
                }
                
                // Kiểm tra trạng thái mới có trong danh sách hợp lệ của OrderType không
                List<OrderStatus> availableStatuses = getAvailableStatusesForOrderType(order.getOrderType());
                if (!availableStatuses.contains(targetStatus)) {
                    failCount++;
                    errorMessages.add("Đơn hàng #" + orderId + ": Trạng thái không hợp lệ cho loại đơn hàng này");
                    continue;
                }
                
                // Validation luồng theo OrderType
                boolean isValidTransition = false;
                
                if (order.getOrderType() == OrderType.COD) {
                    if (action.equals("confirm")) {
                        isValidTransition = (oldStatus == OrderStatus.PENDING);
                    } else if (action.equals("complete")) {
                        isValidTransition = (oldStatus == OrderStatus.CONFIRMED_COMPLETION);
                    } else if (action.equals("cancel")) {
                        isValidTransition = true; // Có thể hủy từ bất kỳ trạng thái nào
                    }
                } else if (order.getOrderType() == OrderType.ONLINE) {
                    if (action.equals("complete")) {
                        // ONLINE: OUT_FOR_DELIVERY → COMPLETED
                        isValidTransition = (oldStatus == OrderStatus.OUT_FOR_DELIVERY);
                    } else if (action.equals("cancel")) {
                        isValidTransition = true; // Có thể hủy từ bất kỳ trạng thái nào
                    }
                    // ONLINE không có CONFIRMED, nên không có action "confirm"
                    if (action.equals("confirm")) {
                        isValidTransition = false;
                    }
                }
                
                if (!isValidTransition) {
                    failCount++;
                    errorMessages.add("Đơn hàng #" + orderId + ": Chuyển trạng thái không hợp lệ");
                    continue;
                }
                
                // Cập nhật trạng thái
                order.setStatus(targetStatus);
                orderRepository.save(order);
                successCount++;
                log.info("Cập nhật thành công đơn hàng ID: {} từ {} sang {}", orderId, oldStatus, targetStatus);
                
            } catch (Exception e) {
                failCount++;
                errorMessages.add("Đơn hàng #" + orderId + ": " + e.getMessage());
                log.error("Lỗi khi cập nhật đơn hàng ID: {}", orderId, e);
            }
        }
        
        // Tạo thông báo kết quả
        if (successCount > 0) {
            String successMsg = String.format("Đã %s thành công %d đơn hàng!", actionName, successCount);
            redirectAttributes.addFlashAttribute("successMessage", successMsg);
        }
        
        if (failCount > 0) {
            String errorMsg = String.format("Có %d đơn hàng không thể %s:", failCount, actionName);
            if (errorMessages.size() <= 5) {
                errorMsg += " " + String.join(", ", errorMessages);
            } else {
                errorMsg += " " + String.join(", ", errorMessages.subList(0, 5)) + " và " + (errorMessages.size() - 5) + " đơn hàng khác.";
            }
            redirectAttributes.addFlashAttribute("errorMessage", errorMsg);
        }
        
        log.info("Kết thúc cập nhật hàng loạt: Thành công: {}, Thất bại: {}", successCount, failCount);
        
        return "redirect:/admin/orders";
    }
}

