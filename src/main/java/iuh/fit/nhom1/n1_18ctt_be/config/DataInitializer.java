package iuh.fit.nhom1.n1_18ctt_be.config;

import iuh.fit.nhom1.n1_18ctt_be.models.*;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.*;
import iuh.fit.nhom1.n1_18ctt_be.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

// @Component  // Tạm thời disable DataInitializer///
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    // --- Repositories
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final ProductPriceRepository productPriceRepository;
    private final VoucherRepository voucherRepository;
    private final HotPCConfigRepository hotPCConfigRepository;
    private final HotPCConfigDetailRepository hotPCConfigDetailRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ImportSlipRepository importSlipRepository;
    private final ImportSlipDetailRepository importSlipDetailRepository;
    private final ProductImageRepository productImageRepository;

    private final PasswordEncoder passwordEncoder;
    private final jakarta.persistence.EntityManager entityManager;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        log.info("Bắt đầu khởi tạo dữ liệu mẫu (DataInitializer2)...");

        // --- NHÓM 1 ---
        log.info("Khởi tạo Nhóm 1 (Roles, Categories, Suppliers)...");
        Role adminRole = createRoleIfNotFound(RoleType.ADMIN);
        Role customerRole = createRoleIfNotFound(RoleType.CUSTOMER);
        Role employeeRole = createRoleIfNotFound(RoleType.EMPLOYEE);
        Category catCpu = createCategoryIfNotFound("Bộ vi xử lý (CPU)");
        Category catMain = createCategoryIfNotFound("Bo mạch chủ (Mainboard)");
        Category catRam = createCategoryIfNotFound("Bộ nhớ RAM (RAM)");
        Category catStorage = createCategoryIfNotFound("Ổ cứng (Storage)");
        Category catGpu = createCategoryIfNotFound("Card đồ họa (GPU)");
        createSupplierIfNotFound("Nhà phân phối An Phát", "contact@anphat.com");
        createSupplierIfNotFound("Tổng kho Tin học Minh Hoàng", "sales@minhhoang.com");
        createSupplierIfNotFound("Synnex FPT", "info@synnexfpt.com");
        log.info("Khởi tạo Users...");
        createUserIfNotFound("admin", "admin", "Admin Full Name", "0900000001", adminRole);
        createUserIfNotFound("admin2", "admin2", "Nguyễn Văn Admin", "0900000002", adminRole);
        createUserIfNotFound("employee", "employee", "Nhân viên Kho", "0920000001", employeeRole);
        createUserIfNotFound("user", "user", "User Full Name", "0910000001", customerRole);
        createUserIfNotFound("customer1@example.com", "password123", "Trần Văn An", "0910000002", customerRole);
        createUserIfNotFound("customer2@example.com", "password123", "Lê Thị Bình", "0910000003", customerRole);
        createUserIfNotFound("customer3@example.com", "password123", "Phạm Văn Cường", "0910000004", customerRole);
        createUserIfNotFound("customer4@example.com", "password123", "Hoàng Thị Dung", "0910000005", customerRole);
        createUserIfNotFound("customer5@example.com", "password123", "Nguyễn Văn Em", "0910000006", customerRole);
        createUserIfNotFound("customer6@example.com", "password123", "Võ Thị Phương", "0910000007", customerRole);
        createUserIfNotFound("customer7@example.com", "password123", "Đặng Văn Giang", "0910000008", customerRole);
        createUserIfNotFound("customer8@example.com", "password123", "Bùi Thị Hoa", "0910000009", customerRole);
        
        // Tạo thêm customers trong 3 tháng gần đây
        createCustomersForLast3Months(customerRole);

        // --- NHÓM 2 ---
        log.info("Khởi tạo Nhóm 2 (50 Products, Vouchers, HotPCConfigs)...");
        createCpuProducts(catCpu);
        createMainboardProducts(catMain);
        createRamProducts(catRam);
        createStorageProducts(catStorage);
        createGpuProducts(catGpu);
        
        // Tạo ProductPrices cũ cho một số products
        log.info("Tạo lịch sử giá cho một số products...");
        createOldProductPrices();
        
        // Tạo Vouchers
        log.info("Tạo Vouchers...");
        createVouchers();
        
        // Tạo HotPCConfigs
        log.info("Tạo HotPCConfigs...");
        createHotPCConfigs();


        // --- NHÓM 3 ---
        log.info("Khởi tạo Nhóm 3 (ProductImages, HotPCConfigDetails, Giá Config)...");
        
        // Tạo ProductImages cho tất cả products
        createProductImagesForAllProducts();
        
        // Cập nhật URL của ProductImages bằng mainImageUrl của Product
        updateProductImageUrlsFromMainImage();
        
        // Liên kết HotPCConfig với products và tính giá
        linkHotPCConfigsWithProducts();
        
        // Tạo thêm 10 cấu hình PC
        // createAdditionalPCConfigs();

        // --- NHÓM 4 ---
        log.info("Khởi tạo Nhóm 4 (Dữ liệu giao dịch)...");
        createCartsForAllCustomers();
        // createOrders();
        // createOrdersForLast3Months();
        // createCancelledOrders();
        // createImportSlips();
        // createImportSlipsForLast3Months();


        log.info("Khởi tạo dữ liệu mẫu (DataInitializer) hoàn tất.");
    }

    // --- CÁC HÀM TẠO DỮ LIỆU SẢN PHẨM (NHÓM 2) ---
    // Dữ liệu dựa trên db.sql
    private void createCpuProducts(Category category) {
        log.info("Tạo 10 sản phẩm CPU...");
        createProductIfNotFound("Intel Core i5-13400F", "CPU_INTEL_I5_13400F", 68, category, "10000000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074931/esesnfh8a49eg1h4dglj.png", "LGA1700", null, null, null, null, "{\"coreCount\":10,\"threadCount\":16,\"baseClock\":\"2.5 GHz\",\"boostClock\":\"4.6 GHz\",\"cache\":\"20MB L3 Cache\",\"integratedGraphics\":\"Không có\",\"tdp\":\"65W\"}");
        createProductIfNotFound("AMD Ryzen 5 7600", "CPU_AMD_R5_7600", 50, category, "5190000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074947/thwo5jpjnflcnbljty0x.png", "AM5", null, null, null, null, "{\"coreCount\":6,\"threadCount\":12,\"baseClock\":\"3.8 GHz\",\"boostClock\":\"5.1 GHz\",\"cache\":\"32MB L3 Cache\",\"integratedGraphics\":\"AMD Radeon Graphics\",\"tdp\":\"65W\"}");
        createProductIfNotFound("Intel Core i7-14700K", "CPU_INTEL_I7_14700K", 65, category, "10490000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075307/vzx0wq8dp3idiiyaziog.png", "LGA1700", null, null, null, null, "{\"coreCount\":20,\"threadCount\":28,\"baseClock\":\"3.4 GHz\",\"boostClock\":\"5.6 GHz\",\"cache\":\"33MB L3 Cache\",\"integratedGraphics\":\"Intel UHD Graphics 770\",\"tdp\":\"125W\"}");
        createProductIfNotFound("AMD Ryzen 7 7800X3D", "CPU_AMD_R7_7800X3D", 35, category, "9890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074971/mzwfutonnsbqkomphnm5.png", "AM5", null, null, null, null, "{\"coreCount\":8,\"threadCount\":16,\"baseClock\":\"4.2 GHz\",\"boostClock\":\"5.0 GHz\",\"cache\":\"96MB L3 Cache (3D V-Cache)\",\"integratedGraphics\":\"Không có\",\"tdp\":\"120W\"}");
        createProductIfNotFound("Intel Core i9-14900K", "CPU_INTEL_I9_14900K", 22, category, "15790000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077476/gu3d9ib1jwgee40omxcx.png", "LGA1700", null, null, null, null, "{\"coreCount\":24,\"threadCount\":32,\"baseClock\":\"3.2 GHz\",\"boostClock\":\"6.0 GHz\",\"cache\":\"36MB L3 Cache\",\"integratedGraphics\":\"Intel UHD Graphics 770\",\"tdp\":\"125W\"}");
        createProductIfNotFound("AMD Ryzen 9 7950X3D", "CPU_AMD_R9_7950X3D", 57, category, "17590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074921/be2bp3ynaxgwjbgzlxbd.png", "AM5", null, null, null, null, "{\"coreCount\":16,\"threadCount\":32,\"baseClock\":\"4.2 GHz\",\"boostClock\":\"5.7 GHz\",\"cache\":\"128MB L3 Cache (3D V-Cache)\",\"integratedGraphics\":\"Không có\",\"tdp\":\"120W\"}");
        createProductIfNotFound("Intel Core i3-13100F", "CPU_INTEL_I3_13100F", 59, category, "2890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074891/ywelgydqacsvvfdxiwv2.png", "LGA1700", null, null, null, null, "{\"coreCount\":4,\"threadCount\":8,\"baseClock\":\"3.4 GHz\",\"boostClock\":\"4.5 GHz\",\"cache\":\"12MB L3 Cache\",\"integratedGraphics\":\"Không có\",\"tdp\":\"58W\"}");
        createProductIfNotFound("AMD Ryzen 5 5600X", "CPU_AMD_R5_5600X", 64, category, "3990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074782/byjqxnik2a8uiutkd744.png", "AM4", null, null, null, null, "{\"coreCount\":6,\"threadCount\":12,\"baseClock\":\"3.7 GHz\",\"boostClock\":\"4.6 GHz\",\"cache\":\"32MB L3 Cache\",\"integratedGraphics\":\"Không có\",\"tdp\":\"65W\"}"); // AM4 cho tương thích ngược
        createProductIfNotFound("Intel Core i5-14600K", "CPU_INTEL_I5_14600K", 62, category, "8490000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074880/m24fum4vtzs73ykdch10.png", "LGA1700", null, null, null, null, "{\"coreCount\":14,\"threadCount\":20,\"baseClock\":\"3.5 GHz\",\"boostClock\":\"5.3 GHz\",\"cache\":\"24MB L3 Cache\",\"integratedGraphics\":\"Intel UHD Graphics 770\",\"tdp\":\"125W\"}");
        createProductIfNotFound("AMD Ryzen 7 7700X", "CPU_AMD_R7_7700X", 41, category, "7590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765074865/qexyimbh622s0y37bth1.png", "AM5", null, null, null, null, "{\"coreCount\":8,\"threadCount\":16,\"baseClock\":\"4.5 GHz\",\"boostClock\":\"5.4 GHz\",\"cache\":\"32MB L3 Cache\",\"integratedGraphics\":\"AMD Radeon Graphics\",\"tdp\":\"105W\"}");
    }

    private void createMainboardProducts(Category category) {
        log.info("Tạo 10 sản phẩm Mainboard...");
        createProductIfNotFound("ASUS TUF GAMING B760M-PLUS WIFI D4", "MAIN_ASUS_B760M_D4", 42, category, "4890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075501/mujwghg2a3eru5kt5xlh.png", "LGA1700", "DDR4", null, 2, 4, "{\"chipset\":\"Intel B760\",\"formFactor\":\"Micro-ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC897\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("GIGABYTE B650M AORUS ELITE AX", "MAIN_GIGA_B650M_AX", 45, category, "5350000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075617/eoxlz0lc4d3vfaqjurqp.png", "AM5", "DDR5", null, 2, 4, "{\"chipset\":\"AMD B650\",\"formFactor\":\"Micro-ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC897\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("ASUS ROG STRIX Z790-E GAMING WIFI II", "MAIN_ASUS_Z790E_II", 34, category, "17990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075661/qakwqwntg3cy2c4h8dfm.png", "LGA1700", "DDR5", null, 5, 4, "{\"chipset\":\"Intel Z790\",\"formFactor\":\"ATX\",\"pcieSlots\":\"1 x PCIe 5.0 x16, 1 x PCIe 4.0 x16, 1 x PCIe 4.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC4080\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("MSI MAG B760M MORTAR WIFI DDR4", "MAIN_MSI_B760M_MORTAR_D4", 54, category, "5190000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075748/mcrduiezzpz5pn34qpyx.png", "LGA1700", "DDR4", null, 2, 6, "{\"chipset\":\"Intel B760\",\"formFactor\":\"Micro-ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC897\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("ASUS TUF GAMING B650-PLUS WIFI", "MAIN_ASUS_B650_PLUS", 41, category, "5790000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076070/ctghny6osyfiowzyh6yj.jpg", "AM5", "DDR5", null, 3, 4, "{\"chipset\":\"AMD B650\",\"formFactor\":\"ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x16, 2 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC897\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("GIGABYTE Z790 AORUS ELITE AX", "MAIN_GIGA_Z790_AX", 15, category, "7290000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075956/kalc5fukkcjjjnt78caj.jpg", "LGA1700", "DDR5", null, 4, 6, "{\"chipset\":\"Intel Z790\",\"formFactor\":\"ATX\",\"pcieSlots\":\"1 x PCIe 5.0 x16, 1 x PCIe 4.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC1220\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("ASRock B760M Pro RS/D4", "MAIN_ASROCK_B760M_PRO_D4", 55, category, "3450000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075802/nocamnbcogboh2y0p3ln.jpg", "LGA1700", "DDR4", null, 2, 4, "{\"chipset\":\"Intel B760\",\"formFactor\":\"Micro-ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":false,\"bluetooth\":false,\"audioChip\":\"Realtek ALC897\",\"ethernetPort\":\"1GbE\"}");
        createProductIfNotFound("MSI PRO B650M-A WIFI", "MAIN_MSI_B650M_A", 35, category, "4890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765075998/g2qns0gmcb2e2ahxgio2.jpg", "AM5", "DDR5", null, 2, 4, "{\"chipset\":\"AMD B650\",\"formFactor\":\"Micro-ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC897\",\"ethernetPort\":\"2.5GbE\"}");
        createProductIfNotFound("ASUS ROG STRIX B550-F GAMING WIFI II", "MAIN_ASUS_B550F_II", 36, category, "4590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076150/cg7uhnswanqeytbwgte0.jpg", "AM4", "DDR4", null, 2, 6, "{\"chipset\":\"AMD B550\",\"formFactor\":\"ATX\",\"pcieSlots\":\"1 x PCIe 4.0 x16, 1 x PCIe 3.0 x16, 2 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC1220\",\"ethernetPort\":\"2.5GbE\"}"); // AM4
        createProductIfNotFound("GIGABYTE X670 AORUS ELITE AX", "MAIN_GIGA_X670_AX", 11, category, "8390000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076199/mqzubirdqqnoo0pfqjq7.jpg", "AM5", "DDR5", null, 4, 6, "{\"chipset\":\"AMD X670\",\"formFactor\":\"ATX\",\"pcieSlots\":\"1 x PCIe 5.0 x16, 1 x PCIe 4.0 x16, 1 x PCIe 3.0 x1\",\"wifi\":true,\"bluetooth\":true,\"audioChip\":\"Realtek ALC1220\",\"ethernetPort\":\"2.5GbE\"}");
    }

    private void createRamProducts(Category category) {
        log.info("Tạo 10 sản phẩm RAM...");
        createProductIfNotFound("Kingston Fury Beast 16GB (2x8GB) 3200MHz DDR4", "RAM_KING_16GB_DDR4", 110, category, "1750000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076350/de58wxqpkiae3c3iqbgr.jpg", null, "DDR4", null, null, null, "{\"capacityPerModule\":\"8GB\",\"kitCapacity\":\"16GB (2x8GB)\",\"speed\":\"3200 MHz\",\"latency\":\"CL16\",\"voltage\":\"1.35V\",\"ecc\":false}");
        createProductIfNotFound("Corsair Vengeance 32GB (2x16GB) 5600MHz DDR5", "RAM_COR_32GB_DDR5", 60, category, "3190000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076356/y1w0ietvwk7rkbqnjbjd.png", null, "DDR5", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"5600 MHz\",\"latency\":\"CL36\",\"voltage\":\"1.25V\",\"ecc\":false}");
        createProductIfNotFound("G.Skill Trident Z5 RGB 32GB (2x16GB) 6000MHz DDR5", "RAM_GSKILL_32GB_DDR5_6000", 73, category, "3690000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076650/guzbic7bcfhkv0oforbe.jpg", null, "DDR5", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"6000 MHz\",\"latency\":\"CL30\",\"voltage\":\"1.35V\",\"ecc\":false}");
        createProductIfNotFound("Kingston Fury Renegade 32GB (2x16GB) 3600MHz DDR4", "RAM_KING_32GB_DDR4_3600", 137, category, "2890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076651/knrv0wppf51ww6cwxigh.jpg", null, "DDR4", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"3600 MHz\",\"latency\":\"CL18\",\"voltage\":\"1.35V\",\"ecc\":false}");
        createProductIfNotFound("Corsair Dominator Platinum 32GB (2x16GB) 6200MHz DDR5", "RAM_COR_DOM_32GB_DDR5_6200", 29, category, "4990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076653/enmjxg8a0lthj74kxvjq.jpg", null, "DDR5", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"6200 MHz\",\"latency\":\"CL36\",\"voltage\":\"1.35V\",\"ecc\":false}");
        createProductIfNotFound("TeamGroup T-Force Delta 16GB (2x8GB) 3600MHz DDR4", "RAM_TEAM_16GB_DDR4_3600", 107, category, "1990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076655/rl5m45r0ihhacvrfegmb.jpg", null, "DDR4", null, null, null, "{\"capacityPerModule\":\"8GB\",\"kitCapacity\":\"16GB (2x8GB)\",\"speed\":\"3600 MHz\",\"latency\":\"CL18\",\"voltage\":\"1.35V\",\"ecc\":false}");
        createProductIfNotFound("Kingston Fury Beast 32GB (2x16GB) 5200MHz DDR5", "RAM_KING_32GB_DDR5_5200", 85, category, "2990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076657/nksy6lklw3rpsxbhcwn0.jpg", null, "DDR5", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"5200 MHz\",\"latency\":\"CL40\",\"voltage\":\"1.25V\",\"ecc\":false}");
        createProductIfNotFound("Corsair Vengeance LPX 16GB (2x8GB) 3200MHz DDR4", "RAM_COR_LPX_16GB_DDR4", 113, category, "1690000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076659/sbi3xyyrz9zjwkluw2pu.jpg", null, "DDR4", null, null, null, "{\"capacityPerModule\":\"8GB\",\"kitCapacity\":\"16GB (2x8GB)\",\"speed\":\"3200 MHz\",\"latency\":\"CL16\",\"voltage\":\"1.35V\",\"ecc\":false}");
        createProductIfNotFound("G.Skill Ripjaws S5 32GB (2x16GB) 5600MHz DDR5", "RAM_GSKILL_RIP_32GB_DDR5", 135, category, "3090000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076661/qkvuymiqroyuo7untdfx.jpg", null, "DDR5", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"5600 MHz\",\"latency\":\"CL36\",\"voltage\":\"1.25V\",\"ecc\":false}");
        createProductIfNotFound("TeamGroup T-Create Expert 32GB (2x16GB) 3200MHz DDR4", "RAM_TEAM_EXP_32GB_DDR4", 80, category, "2590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765076664/oqwyhsliwbfzuszjk0fs.png", null, "DDR4", null, null, null, "{\"capacityPerModule\":\"16GB\",\"kitCapacity\":\"32GB (2x16GB)\",\"speed\":\"3200 MHz\",\"latency\":\"CL16\",\"voltage\":\"1.35V\",\"ecc\":false}");
    }

    private void createStorageProducts(Category category) {
        log.info("Tạo 10 sản phẩm Storage...");
        createProductIfNotFound("Samsung 980 PRO 1TB NVMe Gen4", "SSD_SS_980PRO_1TB", 82, category, "2890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077109/apcktcasvrrndee90wes.png", null, null, "NVMe", null, null, "{\"capacity\":\"1TB\",\"type\":\"NVMe SSD\",\"readSpeed\":\"7000 MB/s\",\"writeSpeed\":\"5000 MB/s\",\"endurance\":\"600 TBW\",\"mtbf\":\"1.5 Million Hours\"}");
        createProductIfNotFound("Samsung 870 EVO 500GB 2.5 inch SATA III", "SSD_SS_870EVO_500G", 91, category, "1450000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077102/njk6sg1039rfusjd8mgm.jpg", null, null, "SATA", null, null, "{\"capacity\":\"500GB\",\"type\":\"SATA SSD\",\"readSpeed\":\"560 MB/s\",\"writeSpeed\":\"530 MB/s\",\"endurance\":\"300 TBW\",\"mtbf\":\"1.5 Million Hours\"}");
        createProductIfNotFound("Western Digital Black SN850X 1TB NVMe Gen4", "SSD_WD_SN850X_1TB", 79, category, "3190000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077103/uo9fnx3iuexsjrznxhsh.jpg", null, null, "NVMe", null, null, "{\"capacity\":\"1TB\",\"type\":\"NVMe SSD\",\"readSpeed\":\"7300 MB/s\",\"writeSpeed\":\"6300 MB/s\",\"endurance\":\"600 TBW\",\"mtbf\":\"1.75 Million Hours\"}");
        createProductIfNotFound("Kingston NV2 1TB NVMe Gen4", "SSD_KING_NV2_1TB", 141, category, "1890000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077104/jwlj18kh5suhorsw6gsu.jpg", null, null, "NVMe", null, null, "{\"capacity\":\"1TB\",\"type\":\"NVMe SSD\",\"readSpeed\":\"3500 MB/s\",\"writeSpeed\":\"2800 MB/s\",\"endurance\":\"320 TBW\",\"mtbf\":\"1 Million Hours\"}");
        createProductIfNotFound("Samsung 990 PRO 2TB NVMe Gen4", "SSD_SS_990PRO_2TB", 69, category, "5990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077105/frz0t9jyqf4lckiosho7.jpg", null, null, "NVMe", null, null, "{\"capacity\":\"2TB\",\"type\":\"NVMe SSD\",\"readSpeed\":\"7450 MB/s\",\"writeSpeed\":\"6900 MB/s\",\"endurance\":\"1200 TBW\",\"mtbf\":\"1.5 Million Hours\"}");
        createProductIfNotFound("Crucial MX500 1TB 2.5 inch SATA III", "SSD_CRU_MX500_1TB", 105, category, "2190000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077106/vuyksjwqfa1kbeniaiwt.jpg", null, null, "SATA", null, null, "{\"capacity\":\"1TB\",\"type\":\"SATA SSD\",\"readSpeed\":\"560 MB/s\",\"writeSpeed\":\"510 MB/s\",\"endurance\":\"360 TBW\",\"mtbf\":\"1.8 Million Hours\"}");
        createProductIfNotFound("Western Digital Blue SN580 1TB NVMe Gen4", "SSD_WD_SN580_1TB", 75, category, "2090000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077107/khoygsijgh0seesa5u4w.jpg", null, null, "NVMe", null, null, "{\"capacity\":\"1TB\",\"type\":\"NVMe SSD\",\"readSpeed\":\"4150 MB/s\",\"writeSpeed\":\"4150 MB/s\",\"endurance\":\"600 TBW\",\"mtbf\":\"1.75 Million Hours\"}");
        createProductIfNotFound("Seagate Barracuda 2TB 3.5 inch 7200RPM", "HDD_SEA_2TB", 59, category, "1590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077108/go557wqpibhifq7cogme.jpg", null, null, "SATA", null, null, "{\"capacity\":\"2TB\",\"type\":\"SATA HDD\",\"readSpeed\":\"210 MB/s\",\"writeSpeed\":\"210 MB/s\",\"endurance\":\"N/A\",\"mtbf\":\"1 Million Hours\"}");
        createProductIfNotFound("Kingston KC3000 1TB NVMe Gen4", "SSD_KING_KC3000_1TB", 104, category, "2690000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077109/ywbo9ro5xyluydfgjrp3.jpg", null, null, "NVMe", null, null, "{\"capacity\":\"1TB\",\"type\":\"NVMe SSD\",\"readSpeed\":\"7000 MB/s\",\"writeSpeed\":\"6000 MB/s\",\"endurance\":\"800 TBW\",\"mtbf\":\"1.5 Million Hours\"}");
        createProductIfNotFound("Western Digital Red Plus 4TB 3.5 inch 5400RPM", "HDD_WD_RED_4TB", 50, category, "3490000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077110/bblruth4bydjq4knlln4.jpg", null, null, "SATA", null, null, "{\"capacity\":\"4TB\",\"type\":\"SATA HDD\",\"readSpeed\":\"180 MB/s\",\"writeSpeed\":\"180 MB/s\",\"endurance\":\"N/A\",\"mtbf\":\"1 Million Hours\"}");
    }

    private void createGpuProducts(Category category) {
        log.info("Tạo 10 sản phẩm GPU...");
        createProductIfNotFound("GIGABYTE GeForce RTX 4060 GAMING OC 8G", "GPU_GIGA_RTX4060_8G", 31, category, "8990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077353/db3qcuu6blmtvoeil5dl.jpg", null, null, null, null, null, "{\"vram\":\"8GB\",\"vramType\":\"GDDR6\",\"gpuClock\":\"1830 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 8-pin\",\"suggestedPsu\":\"550W\"}");
        createProductIfNotFound("ASUS TUF Gaming GeForce RTX 4070 Ti SUPER 16GB", "GPU_ASUS_RTX4070TIS_16G", 44, category, "24990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077353/d5xsnghzghlq7yxaacyo.jpg", null, null, null, null, null, "{\"vram\":\"16GB\",\"vramType\":\"GDDR6X\",\"gpuClock\":\"2340 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 16-pin\",\"suggestedPsu\":\"750W\"}");
        createProductIfNotFound("MSI GeForce RTX 4070 SUPER 12G VENTUS 2X OC", "GPU_MSI_RTX4070S_12G", 34, category, "17490000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077365/ldllrbq2jcdiwaqualgj.jpg", null, null, null, null, null, "{\"vram\":\"12GB\",\"vramType\":\"GDDR6X\",\"gpuClock\":\"1980 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 16-pin\",\"suggestedPsu\":\"650W\"}");
        createProductIfNotFound("GIGABYTE GeForce RTX 4080 SUPER GAMING OC 16G", "GPU_GIGA_RTX4080S_16G", 5, category, "31990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077363/wzkjpaiortlomtjd5bxy.jpg", null, null, null, null, null, "{\"vram\":\"16GB\",\"vramType\":\"GDDR6X\",\"gpuClock\":\"2295 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 16-pin\",\"suggestedPsu\":\"850W\"}");
        createProductIfNotFound("ASUS DUAL GeForce RTX 4060 Ti OC 8GB", "GPU_ASUS_RTX4060TI_8G", 66, category, "11590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077362/rd2gpodzfcsv115x5p8w.jpg", null, null, null, null, null, "{\"vram\":\"8GB\",\"vramType\":\"GDDR6\",\"gpuClock\":\"2535 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 16-pin\",\"suggestedPsu\":\"600W\"}");
        createProductIfNotFound("MSI GeForce RTX 4090 SUPRIM LIQUID X 24G", "GPU_MSI_RTX4090_LIQ_24G", 45, category, "59990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077360/rzbgxtpf1c6xfakmj0af.jpg", null, null, null, null, null, "{\"vram\":\"24GB\",\"vramType\":\"GDDR6X\",\"gpuClock\":\"2230 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 16-pin\",\"suggestedPsu\":\"1000W\"}");
        createProductIfNotFound("GIGABYTE GeForce RTX 3060 WINDFORCE OC 12G", "GPU_GIGA_RTX3060_12G", 62, category, "7590000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077359/hcidwcffqaz4tvca8enh.jpg", null, null, null, null, null, "{\"vram\":\"12GB\",\"vramType\":\"GDDR6\",\"gpuClock\":\"1777 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 8-pin\",\"suggestedPsu\":\"550W\"}");
        createProductIfNotFound("ASUS TUF Gaming Radeon RX 7800 XT OC 16GB", "GPU_ASUS_RX7800XT_16G", 41, category, "15990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077358/wf24nx40oxguubn5bp1i.jpg", null, null, null, null, null, "{\"vram\":\"16GB\",\"vramType\":\"GDDR6\",\"gpuClock\":\"2124 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"2 x 8-pin\",\"suggestedPsu\":\"750W\"}");
        createProductIfNotFound("MSI GeForce RTX 4060 VENTUS 2X BLACK 8G OC", "GPU_MSI_RTX4060_8G", 34, category, "8490000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077356/mht1ujvuy17qvbglmyas.jpg", null, null, null, null, null, "{\"vram\":\"8GB\",\"vramType\":\"GDDR6\",\"gpuClock\":\"1830 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":3,\"hdmiPorts\":1,\"powerConnectors\":\"1 x 8-pin\",\"suggestedPsu\":\"550W\"}");
        createProductIfNotFound("GIGABYTE Radeon RX 7900 XTX GAMING OC 24G", "GPU_GIGA_RX7900XTX_24G", 32, category, "28990000", "https://res.cloudinary.com/dqxfeattc/image/upload/v1765077355/nqdkb18nzp0io0vw2vcd.jpg", null, null, null, null, null, "{\"vram\":\"24GB\",\"vramType\":\"GDDR6\",\"gpuClock\":\"2000 MHz\",\"interface\":\"PCIe 4.0 x16\",\"displayPorts\":2,\"hdmiPorts\":1,\"powerConnectors\":\"2 x 8-pin\",\"suggestedPsu\":\"850W\"}");
    }

    // --- CÁC HÀM TIỆN ÍCH (HELPER METHODS) ---
    private Role createRoleIfNotFound(RoleType roleType) {
        Optional<Role> roleOpt = roleRepository.findByRoleName(roleType);
        if (roleOpt.isEmpty()) {
            Role newRole = Role.builder().roleName(roleType).build();
            log.info("Tạo mới role: {}", roleType.name());
            return roleRepository.save(newRole);
        }
        return roleOpt.get();
    }

    private void createUserIfNotFound(String email, String rawPassword, String fullName, String phoneNumber, Role role) {
        if (userRepository.findByEmail(email).isEmpty()) {
            User newUser = User.builder()
                    .email(email)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .fullName(fullName)
                    .phoneNumber(phoneNumber)
                    .role(role)
                    .status(UserStatus.ACTIVE)
                    .build();
            log.info("Tạo mới user: {}", email);
            userRepository.save(newUser);
        }
    }

    /**
     * Tạo customers trong 3 tháng gần đây với createdAt được set ngẫu nhiên
     */
    private void createCustomersForLast3Months(Role customerRole) {
        log.info("Tạo customers trong 3 tháng gần đây...");
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeMonthsAgo = now.minusMonths(3);
        
        // Danh sách tên và họ phổ biến ở Việt Nam
        String[] firstNames = {"An", "Bình", "Cường", "Dung", "Em", "Phương", "Giang", "Hoa", "Hùng", "Lan", 
                               "Minh", "Nga", "Oanh", "Phong", "Quang", "Sơn", "Thảo", "Uyên", "Vinh", "Yến"};
        String[] lastNames = {"Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Võ", "Đặng", "Bùi", "Đỗ", "Hồ", 
                             "Ngô", "Dương", "Lý", "Vũ", "Đinh", "Phan", "Trương", "Cao", "Lương", "Tôn"};
        
        // Tạo 50 customers
        int customersToCreate = 50;
        int createdCount = 0;
        Random random = new Random();
        int emailCounter = 10; // Bắt đầu từ customer10
        
        for (int i = 0; i < customersToCreate; i++) {
            // Tạo email unique
            String email = "customer" + emailCounter + "@example.com";
            emailCounter++;
            
            // Kiểm tra email đã tồn tại chưa
            if (userRepository.findByEmail(email).isPresent()) {
                continue;
            }
            
            // Tạo tên ngẫu nhiên
            String lastName = lastNames[random.nextInt(lastNames.length)];
            String firstName = firstNames[random.nextInt(firstNames.length)];
            String fullName = lastName + " " + firstName;
            
            // Tạo số điện thoại unique
            String phoneNumber = "09" + String.format("%08d", 10000000 + emailCounter + i);
            
            // Tạo địa chỉ ngẫu nhiên
            String address = (random.nextInt(999) + 1) + " Đường " + (char)('A' + random.nextInt(26)) + 
                           ", Phường " + (random.nextInt(20) + 1) + 
                           ", Quận " + (random.nextInt(12) + 1) + ", TP. HCM";
            
            // Chọn ngày tạo ngẫu nhiên trong 3 tháng
            long daysBetween = ChronoUnit.DAYS.between(threeMonthsAgo, now);
            long randomDays = random.nextInt((int) daysBetween);
            LocalDateTime createdAt = threeMonthsAgo.plusDays(randomDays)
                    .plusHours(random.nextInt(24))
                    .plusMinutes(random.nextInt(60))
                    .plusSeconds(random.nextInt(60));
            
            // Tạo user
            User newUser = User.builder()
                    .email(email)
                    .passwordHash(passwordEncoder.encode("password123"))
                    .fullName(fullName)
                    .phoneNumber(phoneNumber)
                    .address(address)
                    .role(customerRole)
                    .status(UserStatus.ACTIVE)
                    .build();
            
            // Save user trước
            User savedUser = userRepository.save(newUser);
            
            // Set createdAt bằng reflection hoặc EntityManager
            try {
                // Dùng reflection để set createdAt
                java.lang.reflect.Field createdAtField = User.class.getDeclaredField("createdAt");
                createdAtField.setAccessible(true);
                createdAtField.set(savedUser, createdAt);
                
                // Update lại user với createdAt đã set
                entityManager.merge(savedUser);
                entityManager.flush();
                
                createdCount++;
                log.debug("Tạo customer: {} với createdAt: {}", email, createdAt);
            } catch (Exception e) {
                log.warn("Không thể set createdAt cho user {}: {}", email, e.getMessage());
            }
        }
        
        log.info("Đã tạo {} customers trong 3 tháng gần đây", createdCount);
    }

    private Category createCategoryIfNotFound(String name) {
        Optional<Category> catOpt = categoryRepository.findByCategoryName(name);
        if (catOpt.isEmpty()) {
            Category category = Category.builder()
                    .categoryName(name)
                    .status(CategoryStatus.ACTIVE)
                    .build();
            log.info("Tạo mới category: {}", name);
            return categoryRepository.save(category);
        }
        return catOpt.get();
    }

    private void createSupplierIfNotFound(String name, String contact) {
        if (supplierRepository.findBySupplierName(name).isEmpty()) {
            Supplier supplier = Supplier.builder()
                    .supplierName(name)
                    .contactInfo(contact)
                    .status(SupplierStatus.ACTIVE)
                    .build();
            supplierRepository.save(supplier);
            log.info("Tạo mới supplier: {}", name);
        }
    }


    private void createHotPCConfigIfNotFound(String name, String description, BigDecimal price, String urString) {
        if (hotPCConfigRepository.findByConfigName(name).isEmpty()) {
            HotPCConfig config = HotPCConfig.builder()
                    .configName(name)
                    .description(description)
                    .totalPrice(price)
                    .status(ConfigStatus.ACTIVE)
                    .url(urString)
                    .build();
            hotPCConfigRepository.save(config);
            log.info("Tạo mới HotPCConfig: {}", name);
        }
    }

    private void createProductIfNotFound(String name, String sku, int stock, Category category, String price, String imageUrl,
                                         String socket, String memType, String storageInterface, Integer m2Slots, Integer sataPorts,
                                         String specsJson) {

        if (productRepository.findBySku(sku).isEmpty()) {
            Product product = Product.builder()
                    .productName(name)
                    .sku(sku)
                    .stockQuantity(stock)
                    .category(category)
                    .status(ProductStatus.ACTIVE)
                    .description("Đây là mô tả mẫu cho " + name + ". Thông số kỹ thuật chi tiết sẽ được cập nhật sau.")
                    .mainImageUrl(imageUrl)
                    .socket(socket)
                    .memoryType(memType)
                    .storageInterface(storageInterface)
                    .m2Slots(m2Slots)
                    .sataPorts(sataPorts)
                    .specsJson(specsJson)
                    .build();

            Product savedProduct = productRepository.save(product);
            
            // Không tạo ProductPrice ở đây nữa, sẽ được tạo trong createOldProductPrices()
            // để đảm bảo tất cả giá được tạo cùng lúc với lịch sử giá

            log.info("Tạo mới product: {}", sku);
        }
    }


    // --- CÁC HÀM TIỆN ÍCH CHO NHÓM 3 ---
    private BigDecimal getActivePrice(Product product) {
        return productPriceRepository.findFirstByProductAndEndDateIsNullOrderByStartDateDesc(product)
                .map(ProductPrice::getPrice)
                .orElse(BigDecimal.ZERO);
    }

    private void linkProductToConfig(String configName, String productSku, Map<String, BigDecimal> priceMap) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findByConfigName(configName);
        Optional<Product> productOpt = productRepository.findBySku(productSku);

        if (configOpt.isPresent() && productOpt.isPresent()) {
            HotPCConfig config = configOpt.get();
            Product product = productOpt.get();

            // Kiểm tra xem detail đã tồn tại chưa
            boolean detailExists = hotPCConfigDetailRepository.findByHotPCConfigAndProduct(config, product).isPresent();
            
            if (!detailExists) {
                // Tạo mới detail nếu chưa tồn tại
                HotPCConfigDetail detail = HotPCConfigDetail.builder()
                        .hotPCConfig(config)
                        .product(product)
                        .build();
                hotPCConfigDetailRepository.save(detail);
                log.info("Đã tạo mới liên kết {} vào {}", productSku, configName);
            } else {
                log.debug("Liên kết {} vào {} đã tồn tại, bỏ qua tạo mới", productSku, configName);
            }
            
            // Luôn cộng giá vào priceMap (kể cả khi detail đã tồn tại) để đảm bảo tính đúng tổng giá
            BigDecimal productPrice = getActivePrice(product);
            if (productPrice.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal currentTotalPrice = priceMap.getOrDefault(configName, BigDecimal.ZERO);
                priceMap.put(configName, currentTotalPrice.add(productPrice));
                log.debug("Cộng giá {} cho {}, tổng hiện tại: {}", productPrice, configName, priceMap.get(configName));
            } else {
                log.warn("Product {} không có giá hoặc giá = 0", productSku);
            }
        } else {
            if (configOpt.isEmpty()) {
                log.warn("Không tìm thấy HotPCConfig với tên: {}", configName);
            }
            if (productOpt.isEmpty()) {
                log.warn("Không tìm thấy Product với SKU: {}", productSku);
            }
        }
    }

    private void updateConfigPrices(Map<String, BigDecimal> priceMap) {
        for (Map.Entry<String, BigDecimal> entry : priceMap.entrySet()) {
            hotPCConfigRepository.findByConfigName(entry.getKey()).ifPresent(config -> {
                config.setTotalPrice(entry.getValue());
                hotPCConfigRepository.save(config);
                log.info("Cập nhật giá cho {}: {}", config.getConfigName(), config.getTotalPrice());
            });
        }
    }

    // --- HÀM MỚI CHO PRODUCTIMAGE ---

    /**
     * Hàm tiện ích tạo ProductImage (ảnh gallery)
     */
    private void createProductImageIfNotFound(String productSku, String imageUrl) {
        productRepository.findBySku(productSku).ifPresent(product -> {
            // Kiểm tra xem ảnh này đã tồn tại cho sản phẩm này chưa
            if (productImageRepository.findByProductAndUrl(product, imageUrl).isEmpty()) {
                ProductImage image = ProductImage.builder()
                        .product(product)
                        .url(imageUrl)
                        .build();
                productImageRepository.save(image);
                log.info("Tạo ProductImage: {} cho SKU: {}", imageUrl, productSku);
            }
        });
    }

    // --- CÁC HÀM TIỆN ÍCH CHO NHÓM 4 ---
    private void createSampleCart() {
        Optional<User> userOpt = userRepository.findByEmail("user");
        if (userOpt.isEmpty()) return;
        User user = userOpt.get();

        Cart cart = createCartIfNotFound(user);
        addItemToCart(cart, "CPU_INTEL_I5_13400F", 1);
        addItemToCart(cart, "GPU_GIGA_RTX4060_8G", 1);
        log.info("Tạo giỏ hàng mẫu cho 'user'");
    }

    private Cart createCartIfNotFound(User user) {
        return cartRepository.findByUser(user).orElseGet(() -> {
            Cart newCart = Cart.builder().user(user).build();
            return cartRepository.save(newCart);
        });
    }

    private void addItemToCart(Cart cart, String productSku, int quantity) {
        productRepository.findBySku(productSku).ifPresent(product -> {
            if (cartItemRepository.findByCartAndProduct(cart, product).isEmpty()) {
                CartItem item = CartItem.builder()
                        .cart(cart)
                        .product(product)
                        .quantity(quantity)
                        .build();
                cartItemRepository.save(item);
            }
        });
    }

    private void createSampleOrder() {
        if (orderRepository.count() > 0) return;
        Optional<User> userOpt = userRepository.findByEmail("user");
        Optional<Product> productOpt = productRepository.findBySku("MAIN_ASUS_B760M_D4");

        if (userOpt.isPresent() && productOpt.isPresent()) {
            User user = userOpt.get();
            Product product = productOpt.get();
            BigDecimal price = getActivePrice(product);

            Order order = Order.builder()
                    .user(user)
                    .orderDate(LocalDateTime.now().minusDays(7))
                    .status(OrderStatus.COMPLETED)
                    .orderType(OrderType.COD)
                    .recipientName(user.getFullName())
                    .shippingAddress("123 Đường ABC, Phường 1, Quận 1, TP. HCM")
                    .shippingPhone("0901234567")
                    .totalPrice(price)
                    .build();
            Order savedOrder = orderRepository.save(order);

            OrderDetail detail = OrderDetail.builder()
                    .order(savedOrder)
                    .product(product)
                    .quantity(1)
                    .unitPrice(price)
                    .build();
            orderDetailRepository.save(detail);

            log.info("Tạo đơn hàng mẫu cho 'user'");
        }
    }

    private void createSampleImportSlip() {
        if (importSlipRepository.count() > 0) return;
        Optional<User> adminOpt = userRepository.findByEmail("admin");
        Optional<Supplier> supplierOpt = supplierRepository.findBySupplierName("Nhà phân phối An Phát");
        Optional<Product> productOpt = productRepository.findBySku("CPU_INTEL_I5_13400F");

        if (adminOpt.isPresent() && supplierOpt.isPresent() && productOpt.isPresent()) {
            User admin = adminOpt.get();
            Supplier supplier = supplierOpt.get();
            Product product = productOpt.get();
            BigDecimal importPrice = new BigDecimal("5000000");
            int quantity = 10;
            BigDecimal totalPrice = importPrice.multiply(BigDecimal.valueOf(quantity));

            ImportSlip slip = ImportSlip.builder()
                    .admin(admin)
                    .supplier(supplier)
                    .importDate(LocalDateTime.now().minusDays(3))
                    .status(SlipStatus.COMPLETED)
                    .totalPrice(totalPrice)
                    .build();
            ImportSlip savedSlip = importSlipRepository.save(slip);

            ImportSlipDetail detail = ImportSlipDetail.builder()
                    .importSlip(savedSlip)
                    .product(product)
                    .quantity(quantity)
                    .importPrice(importPrice)
                    .build();
            importSlipDetailRepository.save(detail);

            // Cộng tồn kho vì status = COMPLETED
            product.setStockQuantity(product.getStockQuantity() + quantity);
            productRepository.save(product);

            log.info("Tạo phiếu nhập mẫu cho 'admin' và cập nhật tồn kho");
        }
    }

    // --- CÁC HÀM MỞ RỘNG MỚI ---

    /**
     * Tạo lịch sử giá cho TẤT CẢ products: 3 giá cũ + 1 giá hiện tại
     * Dựa trên dữ liệu từ db.sql: mỗi product có 4 giá với các mốc thời gian:
     * - Giá cũ 1: 2025-06-07 -> 2025-08-06 (cao nhất)
     * - Giá cũ 2: 2025-08-07 -> 2025-10-06
     * - Giá cũ 3: 2025-10-07 -> 2025-12-06
     * - Giá hiện tại: 2025-12-06 -> null
     * Chỉ tạo nếu product chưa có giá nào
     */
    private void createOldProductPrices() {
        List<Product> allProducts = productRepository.findAll();
        int createdCount = 0;
        int skippedCount = 0;
        
        // Các mốc thời gian cố định từ db.sql
        LocalDateTime price1StartDate = LocalDateTime.of(2025, 6, 7, 20, 21, 45, 593471000);
        LocalDateTime price1EndDate = LocalDateTime.of(2025, 8, 6, 20, 21, 45, 593471000);
        LocalDateTime price2StartDate = LocalDateTime.of(2025, 8, 7, 20, 21, 45, 593471000);
        LocalDateTime price2EndDate = LocalDateTime.of(2025, 10, 6, 20, 21, 45, 593471000);
        LocalDateTime price3StartDate = LocalDateTime.of(2025, 10, 7, 20, 21, 45, 593471000);
        LocalDateTime price3EndDate = LocalDateTime.of(2025, 12, 6, 20, 21, 45, 593471000);
        LocalDateTime currentPriceStartDate = LocalDateTime.of(2025, 12, 6, 20, 21, 45, 593471000);
        
        for (Product product : allProducts) {
            // Kiểm tra xem product đã có giá chưa
            long priceCount = productPriceRepository.countByProduct(product);
            if (priceCount > 0) {
                log.debug("Product {} đã có {} giá, bỏ qua", product.getSku(), priceCount);
                skippedCount++;
                continue;
            }
            
            // Lấy giá từ product (giá ban đầu được lưu trong product hoặc từ tham số)
            BigDecimal currentPrice = getProductBasePrice(product);
            
            if (currentPrice.compareTo(BigDecimal.ZERO) > 0) {
                // Tính giá cũ dựa trên giá hiện tại (theo pattern trong db.sql)
                // Giá cũ 1: cao hơn 15%
                BigDecimal price1 = currentPrice.multiply(new BigDecimal("1.15"));
                // Giá cũ 2: cao hơn 10%
                BigDecimal price2 = currentPrice.multiply(new BigDecimal("1.10"));
                // Giá cũ 3: cao hơn 5%
                BigDecimal price3 = currentPrice.multiply(new BigDecimal("1.05"));
                
                // Tạo giá cũ 1 (2025-06-07 -> 2025-08-06)
                ProductPrice oldPrice1 = ProductPrice.builder()
                        .product(product)
                        .price(price1)
                        .startDate(price1StartDate)
                        .endDate(price1EndDate)
                        .build();
                productPriceRepository.save(oldPrice1);
                
                // Tạo giá cũ 2 (2025-08-07 -> 2025-10-06)
                ProductPrice oldPrice2 = ProductPrice.builder()
                        .product(product)
                        .price(price2)
                        .startDate(price2StartDate)
                        .endDate(price2EndDate)
                        .build();
                productPriceRepository.save(oldPrice2);
                
                // Tạo giá cũ 3 (2025-10-07 -> 2025-12-06)
                ProductPrice oldPrice3 = ProductPrice.builder()
                        .product(product)
                        .price(price3)
                        .startDate(price3StartDate)
                        .endDate(price3EndDate)
                        .build();
                productPriceRepository.save(oldPrice3);
                
                // Tạo giá hiện tại (2025-12-06 -> null)
                ProductPrice currentPriceEntity = ProductPrice.builder()
                        .product(product)
                        .price(currentPrice)
                        .startDate(currentPriceStartDate)
                        .endDate(null)
                        .build();
                productPriceRepository.save(currentPriceEntity);
                
                log.info("Tạo 4 giá cho {}: {} -> {} -> {} -> {} (hiện tại)", 
                        product.getSku(), price1, price2, price3, currentPrice);
                createdCount++;
            }
        }
        log.info("Đã tạo lịch sử giá cho {} sản phẩm, bỏ qua {} sản phẩm đã có giá", createdCount, skippedCount);
    }
    
    /**
     * Lấy giá cơ bản của sản phẩm dựa trên SKU
     * Sau khi xóa tất cả ProductPrice, ta luôn lấy giá từ map giá mặc định
     */
    private BigDecimal getProductBasePrice(Product product) {
        return getDefaultPriceBySku(product.getSku());
    }
    
    /**
     * Lấy giá mặc định dựa trên SKU
     * Giá này được lấy từ các hàm createProductIfNotFound
     */
    private BigDecimal getDefaultPriceBySku(String sku) {
        // Map giá mặc định cho từng SKU (dựa trên db.sql)
        Map<String, BigDecimal> priceMap = new HashMap<>();
        
        // CPU
        priceMap.put("CPU_INTEL_I5_13400F", new BigDecimal("10000000"));
        priceMap.put("CPU_AMD_R5_7600", new BigDecimal("5190000"));
        priceMap.put("CPU_INTEL_I7_14700K", new BigDecimal("10490000"));
        priceMap.put("CPU_AMD_R7_7800X3D", new BigDecimal("9890000"));
        priceMap.put("CPU_INTEL_I9_14900K", new BigDecimal("15790000"));
        priceMap.put("CPU_AMD_R9_7950X3D", new BigDecimal("17590000"));
        priceMap.put("CPU_INTEL_I3_13100F", new BigDecimal("2890000"));
        priceMap.put("CPU_AMD_R5_5600X", new BigDecimal("3990000"));
        priceMap.put("CPU_INTEL_I5_14600K", new BigDecimal("8490000"));
        priceMap.put("CPU_AMD_R7_7700X", new BigDecimal("7590000"));
        
        // Mainboard
        priceMap.put("MAIN_ASUS_B760M_D4", new BigDecimal("4890000"));
        priceMap.put("MAIN_GIGA_B650M_AX", new BigDecimal("5350000"));
        priceMap.put("MAIN_ASUS_Z790E_II", new BigDecimal("17990000"));
        priceMap.put("MAIN_MSI_B760M_MORTAR_D4", new BigDecimal("5190000"));
        priceMap.put("MAIN_ASUS_B650_PLUS", new BigDecimal("5790000"));
        priceMap.put("MAIN_GIGA_Z790_AX", new BigDecimal("7290000"));
        priceMap.put("MAIN_ASROCK_B760M_PRO_D4", new BigDecimal("3450000"));
        priceMap.put("MAIN_MSI_B650M_A", new BigDecimal("4890000"));
        priceMap.put("MAIN_ASUS_B550F_II", new BigDecimal("4590000"));
        priceMap.put("MAIN_GIGA_X670_AX", new BigDecimal("8390000"));
        
        // RAM
        priceMap.put("RAM_KING_16GB_DDR4", new BigDecimal("1750000"));
        priceMap.put("RAM_COR_32GB_DDR5", new BigDecimal("3190000"));
        priceMap.put("RAM_GSKILL_32GB_DDR5_6000", new BigDecimal("3690000"));
        priceMap.put("RAM_KING_32GB_DDR4_3600", new BigDecimal("2890000"));
        priceMap.put("RAM_COR_DOM_32GB_DDR5_6200", new BigDecimal("4990000"));
        priceMap.put("RAM_TEAM_16GB_DDR4_3600", new BigDecimal("1990000"));
        priceMap.put("RAM_KING_32GB_DDR5_5200", new BigDecimal("2990000"));
        priceMap.put("RAM_COR_LPX_16GB_DDR4", new BigDecimal("1690000"));
        priceMap.put("RAM_GSKILL_RIP_32GB_DDR5", new BigDecimal("3090000"));
        priceMap.put("RAM_TEAM_EXP_32GB_DDR4", new BigDecimal("2590000"));
        
        // Storage
        priceMap.put("SSD_SS_980PRO_1TB", new BigDecimal("2890000"));
        priceMap.put("SSD_SS_870EVO_500G", new BigDecimal("1450000"));
        priceMap.put("SSD_WD_SN850X_1TB", new BigDecimal("3190000"));
        priceMap.put("SSD_KING_NV2_1TB", new BigDecimal("1890000"));
        priceMap.put("SSD_SS_990PRO_2TB", new BigDecimal("5990000"));
        priceMap.put("SSD_CRU_MX500_1TB", new BigDecimal("2190000"));
        priceMap.put("SSD_WD_SN580_1TB", new BigDecimal("2090000"));
        priceMap.put("HDD_SEA_2TB", new BigDecimal("1590000"));
        priceMap.put("SSD_KING_KC3000_1TB", new BigDecimal("2690000"));
        priceMap.put("HDD_WD_RED_4TB", new BigDecimal("3490000"));
        
        // GPU
        priceMap.put("GPU_GIGA_RTX4060_8G", new BigDecimal("8990000"));
        priceMap.put("GPU_ASUS_RTX4070TIS_16G", new BigDecimal("24990000"));
        priceMap.put("GPU_MSI_RTX4070S_12G", new BigDecimal("17490000"));
        priceMap.put("GPU_GIGA_RTX4080S_16G", new BigDecimal("31990000"));
        priceMap.put("GPU_ASUS_RTX4060TI_8G", new BigDecimal("11590000"));
        priceMap.put("GPU_MSI_RTX4090_LIQ_24G", new BigDecimal("59990000"));
        priceMap.put("GPU_GIGA_RTX3060_12G", new BigDecimal("7590000"));
        priceMap.put("GPU_ASUS_RX7800XT_16G", new BigDecimal("15990000"));
        priceMap.put("GPU_MSI_RTX4060_8G", new BigDecimal("8490000"));
        priceMap.put("GPU_GIGA_RX7900XTX_24G", new BigDecimal("28990000"));
        
        return priceMap.getOrDefault(sku, BigDecimal.ZERO);
    }
    
    /**
     * Lấy stock ban đầu dựa trên SKU
     * Stock này được lấy từ các hàm createProductIfNotFound
     */
    private int getDefaultStockBySku(String sku) {
        // Map stock ban đầu cho từng SKU (dựa trên db.sql và các hàm createProductIfNotFound)
        Map<String, Integer> stockMap = new HashMap<>();
        
        // CPU
        stockMap.put("CPU_INTEL_I5_13400F", 68);
        stockMap.put("CPU_AMD_R5_7600", 50);
        stockMap.put("CPU_INTEL_I7_14700K", 65);
        stockMap.put("CPU_AMD_R7_7800X3D", 35);
        stockMap.put("CPU_INTEL_I9_14900K", 22);
        stockMap.put("CPU_AMD_R9_7950X3D", 57);
        stockMap.put("CPU_INTEL_I3_13100F", 59);
        stockMap.put("CPU_AMD_R5_5600X", 64);
        stockMap.put("CPU_INTEL_I5_14600K", 62);
        stockMap.put("CPU_AMD_R7_7700X", 41);
        
        // Mainboard
        stockMap.put("MAIN_ASUS_B760M_D4", 42);
        stockMap.put("MAIN_GIGA_B650M_AX", 45);
        stockMap.put("MAIN_ASUS_Z790E_II", 34);
        stockMap.put("MAIN_MSI_B760M_MORTAR_D4", 54);
        stockMap.put("MAIN_ASUS_B650_PLUS", 41);
        stockMap.put("MAIN_GIGA_Z790_AX", 15);
        stockMap.put("MAIN_ASROCK_B760M_PRO_D4", 55);
        stockMap.put("MAIN_MSI_B650M_A", 35);
        stockMap.put("MAIN_ASUS_B550F_II", 36);
        stockMap.put("MAIN_GIGA_X670_AX", 11);
        
        // RAM
        stockMap.put("RAM_KING_16GB_DDR4", 110);
        stockMap.put("RAM_COR_32GB_DDR5", 60);
        stockMap.put("RAM_GSKILL_32GB_DDR5_6000", 73);
        stockMap.put("RAM_KING_32GB_DDR4_3600", 137);
        stockMap.put("RAM_COR_DOM_32GB_DDR5_6200", 29);
        stockMap.put("RAM_TEAM_16GB_DDR4_3600", 107);
        stockMap.put("RAM_KING_32GB_DDR5_5200", 85);
        stockMap.put("RAM_COR_LPX_16GB_DDR4", 113);
        stockMap.put("RAM_GSKILL_RIP_32GB_DDR5", 135);
        stockMap.put("RAM_TEAM_EXP_32GB_DDR4", 80);
        
        // Storage
        stockMap.put("SSD_SS_980PRO_1TB", 82);
        stockMap.put("SSD_SS_870EVO_500G", 91);
        stockMap.put("SSD_WD_SN850X_1TB", 79);
        stockMap.put("SSD_KING_NV2_1TB", 141);
        stockMap.put("SSD_SS_990PRO_2TB", 69);
        stockMap.put("SSD_CRU_MX500_1TB", 105);
        stockMap.put("SSD_WD_SN580_1TB", 75);
        stockMap.put("HDD_SEA_2TB", 59);
        stockMap.put("SSD_KING_KC3000_1TB", 104);
        stockMap.put("HDD_WD_RED_4TB", 50);
        
        // GPU
        stockMap.put("GPU_GIGA_RTX4060_8G", 31);
        stockMap.put("GPU_ASUS_RTX4070TIS_16G", 44);
        stockMap.put("GPU_MSI_RTX4070S_12G", 34);
        stockMap.put("GPU_GIGA_RTX4080S_16G", 5);
        stockMap.put("GPU_ASUS_RTX4060TI_8G", 66);
        stockMap.put("GPU_MSI_RTX4090_LIQ_24G", 45);
        stockMap.put("GPU_GIGA_RTX3060_12G", 62);
        stockMap.put("GPU_ASUS_RX7800XT_16G", 41);
        stockMap.put("GPU_MSI_RTX4060_8G", 34);
        stockMap.put("GPU_GIGA_RX7900XTX_24G", 32);
        
        return stockMap.getOrDefault(sku, 0);
    }
    
    /**
     * Reset stock về giá trị ban đầu cho tất cả products
     * Được sử dụng trước khi tạo lại import slips để đảm bảo stock nhất quán
     */
    private void resetProductStocks() {
        log.info("Reset stock về giá trị ban đầu cho tất cả products...");
        List<Product> allProducts = productRepository.findAll();
        for (Product product : allProducts) {
            int defaultStock = getDefaultStockBySku(product.getSku());
            if (defaultStock > 0) {
                product.setStockQuantity(defaultStock);
                productRepository.save(product);
                log.debug("Reset stock cho {}: {}", product.getSku(), defaultStock);
            }
        }
        log.info("Đã reset stock cho {} products", allProducts.size());
    }

    /**
     * Tạo 5-7 vouchers với các loại, trạng thái và thời hạn khác nhau
     */
    private void createVouchers() {
        // Voucher 1: ACTIVE, FIXED_AMOUNT
        createVoucherIfNotFound("KHAITRUONG100K", VoucherType.FIXED_AMOUNT, new BigDecimal("100000"), 
                new BigDecimal("5000000"), 100, LocalDateTime.now().minusDays(10), 
                LocalDateTime.now().plusMonths(6), VoucherStatus.ACTIVE, 5);
        
        // Voucher 2: ACTIVE, PERCENT
        createVoucherIfNotFound("SALE10", VoucherType.PERCENT, new BigDecimal("10"), 
                new BigDecimal("2000000"), 200, LocalDateTime.now().minusDays(5), 
                LocalDateTime.now().plusMonths(3), VoucherStatus.ACTIVE, 12);
        
        // Voucher 3: ACTIVE, FIXED_AMOUNT
        createVoucherIfNotFound("GIAM200K", VoucherType.FIXED_AMOUNT, new BigDecimal("200000"), 
                new BigDecimal("3000000"), 50, LocalDateTime.now(), 
                LocalDateTime.now().plusMonths(2), VoucherStatus.ACTIVE, 0);
        
        // Voucher 4: INACTIVE
        createVoucherIfNotFound("OLDCODE", VoucherType.PERCENT, new BigDecimal("15"), 
                new BigDecimal("1000000"), 100, LocalDateTime.now().minusMonths(2), 
                LocalDateTime.now().plusMonths(1), VoucherStatus.INACTIVE, 0);
        
        // Voucher 5: DEPLETED
        createVoucherIfNotFound("HETLUOT", VoucherType.FIXED_AMOUNT, new BigDecimal("50000"), 
                new BigDecimal("1000000"), 10, LocalDateTime.now().minusMonths(1), 
                LocalDateTime.now().plusMonths(2), VoucherStatus.DEPLETED, 10);
        
        // Voucher 6: EXPIRED
        createVoucherIfNotFound("HETHAN", VoucherType.PERCENT, new BigDecimal("20"), 
                new BigDecimal("5000000"), 50, LocalDateTime.now().minusMonths(3), 
                LocalDateTime.now().minusDays(5), VoucherStatus.EXPIRED, 8);
        
        // Voucher 7: ACTIVE, PERCENT
        createVoucherIfNotFound("BLACKFRIDAY", VoucherType.PERCENT, new BigDecimal("25"), 
                new BigDecimal("10000000"), 30, LocalDateTime.now().minusDays(2), 
                LocalDateTime.now().plusDays(7), VoucherStatus.ACTIVE, 0);
    }

    /**
     * Tạo 3-5 HotPCConfigs
     */
    private void createHotPCConfigs() {
        createHotPCConfigIfNotFound("Cấu hình Gaming Tầm trung B760 + 4060", 
                "Cấu hình gaming tối ưu cho game thủ với CPU Intel i5-13400F, Mainboard B760M, RTX 4060 8GB", 
                new BigDecimal("0"),"https://res.cloudinary.com/dqxfeattc/image/upload/v1765182884/rugyoaw3e1cqq8xrss9p.png");
        
        createHotPCConfigIfNotFound("Cấu hình Workstation Cao cấp AMD", 
                "Cấu hình workstation mạnh mẽ với CPU AMD Ryzen 5 7600, RTX 4070 Ti SUPER 16GB", 
                new BigDecimal("0"),"https://res.cloudinary.com/dqxfeattc/image/upload/v1765182860/h8cblo8q9k6lo2tum6zc.jpg");
        
        createHotPCConfigIfNotFound("Cấu hình Gaming Cao cấp Intel", 
                "Cấu hình gaming cao cấp với Intel i7-14700K, Z790, RTX 4080 SUPER", 
                new BigDecimal("0"),"https://res.cloudinary.com/dqxfeattc/image/upload/v1765182850/uohad5k2qhpbu7ee5y7n.jpg");
        
        createHotPCConfigIfNotFound("Cấu hình Budget Gaming", 
                "Cấu hình gaming giá rẻ với Intel i3-13100F, B760M, RTX 3060 12GB", 
                new BigDecimal("0"),"https://res.cloudinary.com/dqxfeattc/image/upload/v1765182837/pgj4t1xmjzwckbwhultv.jpg");
        
        createHotPCConfigIfNotFound("Cấu hình Workstation Pro", 
                "Cấu hình workstation chuyên nghiệp với AMD Ryzen 9 7950X3D, X670, RTX 4090", 
                new BigDecimal("0"),"https://res.cloudinary.com/dqxfeattc/image/upload/v1765182837/pgj4t1xmjzwckbwhultv.jpg");
    }

    /**
     * Tạo ProductImages cho tất cả products (2-4 ảnh mỗi product)
     * Chỉ tạo nếu product chưa có ảnh nào và có mainImageUrl
     * Tất cả ảnh đều dùng mainImageUrl của product
     */
    private void createProductImagesForAllProducts() {
        List<Product> products = productRepository.findAll();
        int createdCount = 0;
        int skippedCount = 0;
        
        for (Product product : products) {
            // Kiểm tra xem product đã có ảnh chưa
            List<ProductImage> existingImages = productImageRepository.findByProduct(product);
            if (!existingImages.isEmpty()) {
                log.debug("Product {} đã có {} ảnh, bỏ qua", product.getSku(), existingImages.size());
                skippedCount++;
                continue;
            }
            
            // Chỉ tạo ProductImage nếu product có mainImageUrl
            if (product.getMainImageUrl() != null && !product.getMainImageUrl().trim().isEmpty()) {
                String imageUrl = product.getMainImageUrl();
                int imageCountToCreate = 2 + (int)(Math.random() * 3); // 2-4 ảnh
                
                for (int i = 0; i < imageCountToCreate; i++) {
                    ProductImage image = ProductImage.builder()
                            .product(product)
                            .url(imageUrl)
                            .build();
                    productImageRepository.save(image);
                }
                createdCount++;
                log.debug("Tạo {} ProductImages cho product {} từ mainImageUrl", imageCountToCreate, product.getSku());
            } else {
                log.debug("Product {} không có mainImageUrl, bỏ qua", product.getSku());
                skippedCount++;
            }
        }
        log.info("Đã tạo ProductImages cho {} products, bỏ qua {} products", createdCount, skippedCount);
    }

    /**
     * Cập nhật URL của ProductImage đầu tiên bằng mainImageUrl của Product tương ứng
     */
    private void updateProductImageUrlsFromMainImage() {
        log.info("Bắt đầu cập nhật URL của ProductImages từ mainImageUrl của Product...");
        List<Product> products = productRepository.findAll();
        int updatedCount = 0;
        int skippedCount = 0;
        
        for (Product product : products) {
            if (product.getMainImageUrl() == null || product.getMainImageUrl().trim().isEmpty()) {
                log.debug("Product {} không có mainImageUrl, bỏ qua", product.getSku());
                skippedCount++;
                continue;
            }
            
            List<ProductImage> images = productImageRepository.findByProduct(product);
            if (images.isEmpty()) {
                log.debug("Product {} không có ProductImage nào, bỏ qua", product.getSku());
                skippedCount++;
                continue;
            }
            
            // Cập nhật ảnh đầu tiên
            ProductImage firstImage = images.get(0);
            if (!product.getMainImageUrl().equals(firstImage.getUrl())) {
                firstImage.setUrl(product.getMainImageUrl());
                productImageRepository.save(firstImage);
                updatedCount++;
                log.debug("Cập nhật URL cho ảnh đầu tiên của product {}: {}", product.getSku(), product.getMainImageUrl());
            }
        }
        log.info("Đã cập nhật URL cho {} ProductImages, bỏ qua {} products", updatedCount, skippedCount);
    }

    /**
     * Liên kết HotPCConfigs với products và tính giá
     * Đảm bảo ProductPrices đã được tạo trước khi gọi method này
     */
    private void linkHotPCConfigsWithProducts() {
        log.info("Bắt đầu liên kết HotPCConfigs với products và tính giá...");
        Map<String, BigDecimal> configPrices = new HashMap<>();
        
        // Config 1: Gaming Tầm trung
        String config1Name = "Cấu hình Gaming Tầm trung B760 + 4060";
        linkProductToConfig(config1Name, "CPU_INTEL_I5_13400F", configPrices);
        linkProductToConfig(config1Name, "MAIN_ASUS_B760M_D4", configPrices);
        linkProductToConfig(config1Name, "RAM_KING_16GB_DDR4", configPrices);
        linkProductToConfig(config1Name, "SSD_SS_980PRO_1TB", configPrices);
        linkProductToConfig(config1Name, "GPU_GIGA_RTX4060_8G", configPrices);
        
        // Config 2: Workstation AMD
        String config2Name = "Cấu hình Workstation Cao cấp AMD";
        linkProductToConfig(config2Name, "CPU_AMD_R5_7600", configPrices);
        linkProductToConfig(config2Name, "MAIN_GIGA_B650M_AX", configPrices);
        linkProductToConfig(config2Name, "RAM_COR_32GB_DDR5", configPrices);
        linkProductToConfig(config2Name, "SSD_SS_980PRO_1TB", configPrices);
        linkProductToConfig(config2Name, "GPU_ASUS_RTX4070TIS_16G", configPrices);
        
        // Config 3: Gaming Cao cấp Intel
        String config3Name = "Cấu hình Gaming Cao cấp Intel";
        linkProductToConfig(config3Name, "CPU_INTEL_I7_14700K", configPrices);
        linkProductToConfig(config3Name, "MAIN_ASUS_Z790E_II", configPrices);
        linkProductToConfig(config3Name, "RAM_GSKILL_32GB_DDR5_6000", configPrices);
        linkProductToConfig(config3Name, "SSD_SS_990PRO_2TB", configPrices);
        linkProductToConfig(config3Name, "GPU_GIGA_RTX4080S_16G", configPrices);
        
        // Config 4: Budget Gaming
        String config4Name = "Cấu hình Budget Gaming";
        linkProductToConfig(config4Name, "CPU_INTEL_I3_13100F", configPrices);
        linkProductToConfig(config4Name, "MAIN_ASROCK_B760M_PRO_D4", configPrices);
        linkProductToConfig(config4Name, "RAM_KING_16GB_DDR4", configPrices);
        linkProductToConfig(config4Name, "SSD_SS_870EVO_500G", configPrices);
        linkProductToConfig(config4Name, "GPU_GIGA_RTX3060_12G", configPrices);
        
        // Config 5: Workstation Pro
        String config5Name = "Cấu hình Workstation Pro";
        linkProductToConfig(config5Name, "CPU_AMD_R9_7950X3D", configPrices);
        linkProductToConfig(config5Name, "MAIN_GIGA_X670_AX", configPrices);
        linkProductToConfig(config5Name, "RAM_COR_DOM_32GB_DDR5_6200", configPrices);
        linkProductToConfig(config5Name, "SSD_SS_990PRO_2TB", configPrices);
        linkProductToConfig(config5Name, "GPU_MSI_RTX4090_LIQ_24G", configPrices);
        
        // Cập nhật giá cho tất cả configs
        updateConfigPrices(configPrices);
        log.info("Hoàn tất liên kết HotPCConfigs với products. Đã cập nhật giá cho {} configs", configPrices.size());
    }

    /**
     * Tạo thêm 10 cấu hình PC đa dạng
     */
    private void createAdditionalPCConfigs() {
        log.info("Tạo thêm 10 cấu hình PC...");
        Map<String, BigDecimal> configPrices = new HashMap<>();
        
        // Config 6: Gaming Entry Level
        String config6Name = "Cấu hình Gaming Entry Level";
        createHotPCConfigIfNotFound(config6Name,
                "Cấu hình gaming entry level với CPU AMD Ryzen 5 5600X, Mainboard B550, RTX 3060 12GB phù hợp cho game thủ mới bắt đầu",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182837/pgj4t1xmjzwckbwhultv.jpg");
        linkProductToConfig(config6Name, "CPU_AMD_R5_5600X", configPrices);
        linkProductToConfig(config6Name, "MAIN_ASUS_B550F_II", configPrices);
        linkProductToConfig(config6Name, "RAM_KING_16GB_DDR4", configPrices);
        linkProductToConfig(config6Name, "SSD_SS_870EVO_500G", configPrices);
        linkProductToConfig(config6Name, "GPU_GIGA_RTX3060_12G", configPrices);
        
        // Config 7: Streaming PC
        String config7Name = "Cấu hình Streaming PC";
        createHotPCConfigIfNotFound(config7Name,
                "Cấu hình PC chuyên dụng cho streaming với CPU Intel i5-14600K, RTX 4070 SUPER 12GB, RAM 32GB DDR5",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182850/uohad5k2qhpbu7ee5y7n.jpg");
        linkProductToConfig(config7Name, "CPU_INTEL_I5_14600K", configPrices);
        linkProductToConfig(config7Name, "MAIN_MSI_B760M_MORTAR_D4", configPrices);
        linkProductToConfig(config7Name, "RAM_GSKILL_32GB_DDR5_6000", configPrices);
        linkProductToConfig(config7Name, "SSD_SS_980PRO_1TB", configPrices);
        linkProductToConfig(config7Name, "GPU_MSI_RTX4070S_12G", configPrices);
        
        // Config 8: Content Creation
        String config8Name = "Cấu hình Content Creation";
        createHotPCConfigIfNotFound(config8Name,
                "Cấu hình PC chuyên nghiệp cho content creation với CPU AMD Ryzen 7 7700X, RTX 4060 Ti 8GB, Storage 2TB",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182860/h8cblo8q9k6lo2tum6zc.jpg");
        linkProductToConfig(config8Name, "CPU_AMD_R7_7700X", configPrices);
        linkProductToConfig(config8Name, "MAIN_ASUS_B650_PLUS", configPrices);
        linkProductToConfig(config8Name, "RAM_COR_32GB_DDR5", configPrices);
        linkProductToConfig(config8Name, "SSD_SS_990PRO_2TB", configPrices);
        linkProductToConfig(config8Name, "GPU_ASUS_RTX4060TI_8G", configPrices);
        
        // Config 9: High-End Gaming
        String config9Name = "Cấu hình High-End Gaming";
        createHotPCConfigIfNotFound(config9Name,
                "Cấu hình gaming cao cấp với CPU Intel i9-14900K, Mainboard Z790, RTX 4070 Ti SUPER 16GB cho trải nghiệm gaming tuyệt đỉnh",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182884/rugyoaw3e1cqq8xrss9p.png");
        linkProductToConfig(config9Name, "CPU_INTEL_I9_14900K", configPrices);
        linkProductToConfig(config9Name, "MAIN_GIGA_Z790_AX", configPrices);
        linkProductToConfig(config9Name, "RAM_COR_DOM_32GB_DDR5_6200", configPrices);
        linkProductToConfig(config9Name, "SSD_SS_990PRO_2TB", configPrices);
        linkProductToConfig(config9Name, "GPU_ASUS_RTX4070TIS_16G", configPrices);
        
        // Config 10: AMD Gaming Build
        String config10Name = "Cấu hình AMD Gaming Build";
        createHotPCConfigIfNotFound(config10Name,
                "Cấu hình gaming AMD với CPU Ryzen 7 7800X3D, Mainboard B650, RTX 4060 8GB tối ưu cho gaming",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182860/h8cblo8q9k6lo2tum6zc.jpg");
        linkProductToConfig(config10Name, "CPU_AMD_R7_7800X3D", configPrices);
        linkProductToConfig(config10Name, "MAIN_MSI_B650M_A", configPrices);
        linkProductToConfig(config10Name, "RAM_GSKILL_RIP_32GB_DDR5", configPrices);
        linkProductToConfig(config10Name, "SSD_WD_SN850X_1TB", configPrices);
        linkProductToConfig(config10Name, "GPU_MSI_RTX4060_8G", configPrices);
        
        // Config 11: Budget Workstation
        String config11Name = "Cấu hình Budget Workstation";
        createHotPCConfigIfNotFound(config11Name,
                "Cấu hình workstation giá rẻ với CPU Intel i5-13400F, Mainboard B760M, RTX 3060 12GB phù hợp cho công việc văn phòng và thiết kế cơ bản",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182837/pgj4t1xmjzwckbwhultv.jpg");
        linkProductToConfig(config11Name, "CPU_INTEL_I5_13400F", configPrices);
        linkProductToConfig(config11Name, "MAIN_ASROCK_B760M_PRO_D4", configPrices);
        linkProductToConfig(config11Name, "RAM_TEAM_16GB_DDR4_3600", configPrices);
        linkProductToConfig(config11Name, "SSD_CRU_MX500_1TB", configPrices);
        linkProductToConfig(config11Name, "GPU_GIGA_RTX3060_12G", configPrices);
        
        // Config 12: Ultra Gaming
        String config12Name = "Cấu hình Ultra Gaming";
        createHotPCConfigIfNotFound(config12Name,
                "Cấu hình gaming siêu cao cấp với CPU AMD Ryzen 9 7950X3D, Mainboard X670, RTX 4090 24GB cho trải nghiệm gaming 4K/8K",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182850/uohad5k2qhpbu7ee5y7n.jpg");
        linkProductToConfig(config12Name, "CPU_AMD_R9_7950X3D", configPrices);
        linkProductToConfig(config12Name, "MAIN_GIGA_X670_AX", configPrices);
        linkProductToConfig(config12Name, "RAM_COR_DOM_32GB_DDR5_6200", configPrices);
        linkProductToConfig(config12Name, "SSD_SS_990PRO_2TB", configPrices);
        linkProductToConfig(config12Name, "GPU_MSI_RTX4090_LIQ_24G", configPrices);
        
        // Config 13: Intel Budget Build
        String config13Name = "Cấu hình Intel Budget Build";
        createHotPCConfigIfNotFound(config13Name,
                "Cấu hình giá rẻ với CPU Intel i3-13100F, Mainboard B760M, RTX 4060 8GB phù hợp cho người dùng có ngân sách hạn chế",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182837/pgj4t1xmjzwckbwhultv.jpg");
        linkProductToConfig(config13Name, "CPU_INTEL_I3_13100F", configPrices);
        linkProductToConfig(config13Name, "MAIN_ASROCK_B760M_PRO_D4", configPrices);
        linkProductToConfig(config13Name, "RAM_COR_LPX_16GB_DDR4", configPrices);
        linkProductToConfig(config13Name, "SSD_KING_NV2_1TB", configPrices);
        linkProductToConfig(config13Name, "GPU_GIGA_RTX4060_8G", configPrices);
        
        // Config 14: AMD Content Creator
        String config14Name = "Cấu hình AMD Content Creator";
        createHotPCConfigIfNotFound(config14Name,
                "Cấu hình chuyên dụng cho content creator với CPU AMD Ryzen 5 7600, RTX 4070 SUPER 12GB, RAM 32GB DDR5",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182860/h8cblo8q9k6lo2tum6zc.jpg");
        linkProductToConfig(config14Name, "CPU_AMD_R5_7600", configPrices);
        linkProductToConfig(config14Name, "MAIN_GIGA_B650M_AX", configPrices);
        linkProductToConfig(config14Name, "RAM_COR_32GB_DDR5", configPrices);
        linkProductToConfig(config14Name, "SSD_WD_SN850X_1TB", configPrices);
        linkProductToConfig(config14Name, "GPU_MSI_RTX4070S_12G", configPrices);
        
        // Config 15: Intel Pro Workstation
        String config15Name = "Cấu hình Intel Pro Workstation";
        createHotPCConfigIfNotFound(config15Name,
                "Cấu hình workstation chuyên nghiệp với CPU Intel i7-14700K, Mainboard Z790, RTX 4080 SUPER 16GB cho công việc nặng",
                new BigDecimal("0"),
                "https://res.cloudinary.com/dqxfeattc/image/upload/v1765182850/uohad5k2qhpbu7ee5y7n.jpg");
        linkProductToConfig(config15Name, "CPU_INTEL_I7_14700K", configPrices);
        linkProductToConfig(config15Name, "MAIN_ASUS_Z790E_II", configPrices);
        linkProductToConfig(config15Name, "RAM_GSKILL_32GB_DDR5_6000", configPrices);
        linkProductToConfig(config15Name, "SSD_SS_990PRO_2TB", configPrices);
        linkProductToConfig(config15Name, "GPU_GIGA_RTX4080S_16G", configPrices);
        
        // Cập nhật giá cho tất cả configs mới
        updateConfigPrices(configPrices);
        log.info("Hoàn tất tạo thêm 10 cấu hình PC. Đã cập nhật giá cho {} configs", configPrices.size());
    }

    /**
     * Tạo cart cho tất cả customer users dựa trên dữ liệu từ db.sql
     * Chỉ tạo items nếu cart chưa có items nào
     */
    private void createCartsForAllCustomers() {
        // Dữ liệu carts từ db.sql: user_id 4-12 có carts
        Map<Long, Object[][]> cartItemsData = new HashMap<>();
        // Cart 1 (user_id=4): items với product_id 35, 42, 11
        cartItemsData.put(4L, new Object[][]{{35L, 1}, {42L, 1}, {11L, 3}});
        // Cart 2 (user_id=5): items với product_id 35, 11, 41, 31
        cartItemsData.put(5L, new Object[][]{{35L, 3}, {11L, 2}, {41L, 2}, {31L, 3}});
        // Cart 3 (user_id=6): items với product_id 41, 11
        cartItemsData.put(6L, new Object[][]{{41L, 2}, {11L, 3}});
        // Cart 4 (user_id=7): items với product_id 1, 22
        cartItemsData.put(7L, new Object[][]{{1L, 2}, {22L, 3}});
        // Cart 5 (user_id=8): items với product_id 21, 11, 1
        cartItemsData.put(8L, new Object[][]{{21L, 3}, {11L, 3}, {1L, 2}});
        // Cart 6 (user_id=9): items với product_id 2
        cartItemsData.put(9L, new Object[][]{{2L, 2}});
        // Cart 7 (user_id=10): items với product_id 2, 42
        cartItemsData.put(10L, new Object[][]{{2L, 1}, {42L, 1}});
        // Cart 8 (user_id=11): items với product_id 31, 22, 2
        cartItemsData.put(11L, new Object[][]{{31L, 1}, {22L, 3}, {2L, 2}});
        // Cart 9 (user_id=12): items với product_id 2, 21, 42
        cartItemsData.put(12L, new Object[][]{{2L, 3}, {21L, 1}, {42L, 1}});
        
        int createdCount = 0;
        int skippedCount = 0;
        
        for (Map.Entry<Long, Object[][]> entry : cartItemsData.entrySet()) {
            Long userId = entry.getKey();
            Object[][] items = entry.getValue();
            
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                log.warn("Không tìm thấy user với ID: {}", userId);
                continue;
            }
            
            User customer = userOpt.get();
            Cart cart = createCartIfNotFound(customer);
            
            // Kiểm tra xem cart đã có items chưa
            boolean hasItems = cartItemRepository.findAll().stream()
                    .anyMatch(item -> item.getCart().getCartId().equals(cart.getCartId()));
            if (hasItems) {
                log.debug("Cart của user {} đã có items, bỏ qua", customer.getEmail());
                skippedCount++;
                continue;
            }
            
            // Tạo cart items
            for (Object[] itemData : items) {
                Long productId = (Long) itemData[0];
                Integer quantity = (Integer) itemData[1];
                
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    Product product = productOpt.get();
                    if (cartItemRepository.findByCartAndProduct(cart, product).isEmpty()) {
                        CartItem item = CartItem.builder()
                                .cart(cart)
                                .product(product)
                                .quantity(quantity)
                                .build();
                        cartItemRepository.save(item);
                    }
                } else {
                    log.warn("Không tìm thấy product với ID: {}", productId);
                }
            }
            createdCount++;
        }
        log.info("Đã tạo carts cho {} customers, bỏ qua {} customers đã có cart items", createdCount, skippedCount);
    }

    /**
     * Tạo orders dựa trên dữ liệu từ db.sql
     * Chỉ tạo nếu chưa có orders nào
     */
    private void createOrders() {
        // Kiểm tra xem đã có orders chưa
        long existingOrderCount = orderRepository.count();
        if (existingOrderCount > 0) {
            log.info("Đã có {} orders, bỏ qua tạo orders mới", existingOrderCount);
            return;
        }
        
        // Dữ liệu orders từ db.sql
        List<Object[]> ordersData = new java.util.ArrayList<>();
        // Order 1: user_id=12, voucher_id=7, status=COMPLETED, COD, có proof URLs
        ordersData.add(new Object[]{
            12L, 7L, OrderStatus.COMPLETED, OrderType.COD,
            LocalDateTime.of(2025, 11, 24, 20, 21, 46, 915872000),
            new BigDecimal("3442500"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122275/wexckxydg6ol8txtrzcr.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122267/lmdoohaglj5yiwe8vmti.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122285/dkf6kbfbnddrlvdwe8zs.jpg",
            new Object[][]{{19L, 1, new BigDecimal("4590000")}}
        });
        // Order 2: user_id=11, voucher_id=4, status=COMPLETED, ONLINE
        ordersData.add(new Object[]{
            11L, 4L, OrderStatus.COMPLETED, OrderType.ONLINE,
            LocalDateTime.of(2025, 11, 8, 20, 21, 46, 923172000),
            new BigDecimal("132010000"),
            null, null, null,
            new Object[][]{{10L, 2, new BigDecimal("7590000")}, {46L, 1, new BigDecimal("59990000")},
                          {3L, 3, new BigDecimal("10490000")}, {12L, 2, new BigDecimal("5350000")},
                          {11L, 3, new BigDecimal("4890000")}}
        });
        // Order 3: user_id=7, voucher_id=null, status=COMPLETED, ONLINE, có proof URLs
        ordersData.add(new Object[]{
            7L, null, OrderStatus.COMPLETED, OrderType.ONLINE,
            LocalDateTime.of(2025, 11, 27, 20, 21, 46, 936483000),
            new BigDecimal("2890000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119630/lw526ozy7f2ozcfpqkyj.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119618/jlo2hireels35liydwe6.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119605/lhbsqqrhzmucbgx92x7v.jpg",
            new Object[][]{{24L, 1, new BigDecimal("2890000")}}
        });
        // Order 4: user_id=6, voucher_id=null, status=COMPLETED, COD, có proof URLs
        ordersData.add(new Object[]{
            6L, null, OrderStatus.COMPLETED, OrderType.COD,
            LocalDateTime.of(2025, 11, 27, 20, 21, 46, 939481000),
            new BigDecimal("48400000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122883/m2hp2qaskoy2tpt8j3on.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122875/tyo1fjneoevr7tnhop36.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122894/cfmq2pszqm5dt31oyd8u.jpg",
            new Object[][]{{10L, 1, new BigDecimal("7590000")}, {24L, 2, new BigDecimal("2890000")},
                          {41L, 3, new BigDecimal("8990000")}, {28L, 3, new BigDecimal("1690000")},
                          {27L, 1, new BigDecimal("2990000")}}
        });
        // Order 5: user_id=5, voucher_id=null, status=COMPLETED, COD, có proof URLs
        ordersData.add(new Object[]{
            5L, null, OrderStatus.COMPLETED, OrderType.COD,
            LocalDateTime.of(2025, 11, 20, 20, 21, 46, 952560000),
            new BigDecimal("11270000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119708/dhzfmfgspiabvsq8ix96.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119696/fe6d9bt5nv1pr0upmjs2.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119721/h7ntfknvq8p2jtph99by.jpg",
            new Object[][]{{18L, 1, new BigDecimal("4890000")}, {22L, 1, new BigDecimal("3190000")},
                          {33L, 1, new BigDecimal("3190000")}}
        });
        // Order 6: user_id=11, voucher_id=4, status=COMPLETED, ONLINE, có proof URLs
        ordersData.add(new Object[]{
            11L, 4L, OrderStatus.COMPLETED, OrderType.ONLINE,
            LocalDateTime.of(2025, 11, 19, 20, 21, 46, 962367000),
            new BigDecimal("5190000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122190/hgwqvynverdzvo2mdmsu.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122181/eesjkfcswsnifdzyjzdt.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765122168/av6yszrov3y8odzdr4oz.jpg",
            new Object[][]{{2L, 1, new BigDecimal("5190000")}}
        });
        // Order 7: user_id=12, voucher_id=7, status=COMPLETED, ONLINE, có proof URLs (thiếu payment)
        ordersData.add(new Object[]{
            12L, 7L, OrderStatus.COMPLETED, OrderType.ONLINE,
            LocalDateTime.of(2025, 11, 14, 20, 21, 46, 966577000),
            new BigDecimal("64110000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765120227/cmotuzkrlhiuamygpzcx.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765120218/siwn6nnmvilwgalrqvak.jpg",
            null,
            new Object[][]{{3L, 2, new BigDecimal("10490000")}, {14L, 2, new BigDecimal("5190000")},
                          {29L, 2, new BigDecimal("3090000")}, {47L, 3, new BigDecimal("7590000")},
                          {20L, 3, new BigDecimal("8390000")}}
        });
        // Order 8: user_id=9, voucher_id=5, status=PACKING_READY, ONLINE
        ordersData.add(new Object[]{
            9L, 5L, OrderStatus.PACKING_READY, OrderType.ONLINE,
            LocalDateTime.of(2025, 11, 9, 20, 21, 46, 981867000),
            new BigDecimal("17060000"),
            null, null, null,
            new Object[][]{{39L, 3, new BigDecimal("2690000")}, {41L, 1, new BigDecimal("8990000")}}
        });
        // Order 9: user_id=9, voucher_id=null, status=COMPLETED, COD, có proof URLs
        ordersData.add(new Object[]{
            9L, null, OrderStatus.COMPLETED, OrderType.COD,
            LocalDateTime.of(2025, 11, 30, 20, 21, 46, 991932000),
            new BigDecimal("44450000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765120265/nbq5qm93vkzs8butcpqx.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765120254/ygrbtovtjrerklxssgpz.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765120281/p4hiuz9hagmjertaqd3x.jpg",
            new Object[][]{{47L, 3, new BigDecimal("7590000")}, {37L, 2, new BigDecimal("2090000")},
                          {12L, 3, new BigDecimal("5350000")}, {32L, 1, new BigDecimal("1450000")}}
        });
        // Order 10: user_id=4, voucher_id=1, status=COMPLETED, ONLINE, có proof URLs
        ordersData.add(new Object[]{
            4L, 1L, OrderStatus.COMPLETED, OrderType.ONLINE,
            LocalDateTime.of(2025, 11, 29, 20, 21, 47, 2744000),
            new BigDecimal("90990000"),
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765123442/zppecgcdbo3vsv3f6kph.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765123436/qmuvvuxhviaomalhdkth.jpg",
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765123428/uic8nxrgbemdoo9gn8af.jpg",
            new Object[][]{{25L, 3, new BigDecimal("4990000")}, {45L, 1, new BigDecimal("11590000")},
                          {3L, 3, new BigDecimal("10490000")}, {49L, 3, new BigDecimal("8490000")},
                          {47L, 1, new BigDecimal("7590000")}}
        });
        // Order 11: user_id=8, voucher_id=5, status=OUT_FOR_DELIVERY, COD, có packing proof
        ordersData.add(new Object[]{
            8L, 5L, OrderStatus.OUT_FOR_DELIVERY, OrderType.COD,
            LocalDateTime.of(2025, 11, 9, 20, 21, 47, 14079000),
            new BigDecimal("150440000"),
            null,
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765124120/xfusqxq2hudo97lh14ev.jpg",
            null,
            new Object[][]{{46L, 2, new BigDecimal("59990000")}, {41L, 3, new BigDecimal("8990000")},
                          {40L, 1, new BigDecimal("3490000")}}
        });
        // Order 12: user_id=6, voucher_id=null, status=COMPLETED, COD, có packing proof
        ordersData.add(new Object[]{
            6L, null, OrderStatus.COMPLETED, OrderType.COD,
            LocalDateTime.of(2025, 11, 16, 20, 21, 47, 21146000),
            new BigDecimal("50340000"),
            null,
            "https://res.cloudinary.com/dqxfeattc/image/upload/v1765119243/u7nsgnqlieuyphjleduk.jpg",
            null,
            new Object[][]{{45L, 3, new BigDecimal("11590000")}, {2L, 3, new BigDecimal("5190000")}}
        });
        
        for (Object[] orderData : ordersData) {
            Long userId = (Long) orderData[0];
            Long voucherId = (Long) orderData[1];
            OrderStatus status = (OrderStatus) orderData[2];
            OrderType orderType = (OrderType) orderData[3];
            LocalDateTime orderDate = (LocalDateTime) orderData[4];
            BigDecimal totalPrice = (BigDecimal) orderData[5];
            String deliveryProofUrl = (String) orderData[6];
            String packingProofUrl = (String) orderData[7];
            String paymentProofUrl = (String) orderData[8];
            Object[][] detailsData = (Object[][]) orderData[9];
            
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                log.warn("Không tìm thấy user với ID: {}", userId);
                continue;
            }
            
            User customer = userOpt.get();
            Optional<Voucher> voucherOpt = voucherId != null ? voucherRepository.findById(voucherId) : Optional.empty();
            
            Order order = Order.builder()
                    .user(customer)
                    .orderDate(orderDate)
                    .status(status)
                    .orderType(orderType)
                    .recipientName(customer.getFullName())
                    .shippingAddress("123 Đường ABC, Phường " + (ordersData.indexOf(orderData)+1) + ", Quận " + ((ordersData.indexOf(orderData)%10)+1) + ", TP. HCM")
                    .shippingPhone(customer.getPhoneNumber())
                    .totalPrice(totalPrice)
                    .voucher(voucherOpt.orElse(null))
                    .deliveryProofUrl(deliveryProofUrl)
                    .packingProofUrl(packingProofUrl)
                    .paymentProofUrl(paymentProofUrl)
                    .build();
            
            Order savedOrder = orderRepository.save(order);
            
            // Tạo order details
            for (Object[] detailData : detailsData) {
                Long productId = (Long) detailData[0];
                Integer quantity = (Integer) detailData[1];
                BigDecimal unitPrice = (BigDecimal) detailData[2];
                
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    OrderDetail detail = OrderDetail.builder()
                            .order(savedOrder)
                            .product(productOpt.get())
                            .quantity(quantity)
                            .unitPrice(unitPrice)
                            .build();
                    orderDetailRepository.save(detail);
                } else {
                    log.warn("Không tìm thấy product với ID: {}", productId);
                }
            }
        }
        log.info("Đã tạo {} orders", ordersData.size());
    }

    /**
     * Tạo đơn hàng mẫu trong 3 tháng gần đây
     * Tất cả đơn hàng đều có trạng thái COMPLETED và các proof URLs
     */
    private void createOrdersForLast3Months() {
        log.info("Tạo đơn hàng mẫu trong 3 tháng gần đây...");
        
        // Các proof URLs cố định
        String packingProofUrl = "https://res.cloudinary.com/dqxfeattc/image/upload/v1765390338/donggoi_ted4cv.jpg";
        String deliveryProofUrl = "https://res.cloudinary.com/dqxfeattc/image/upload/v1765390338/giaohang_okr13c.jpg";
        String paymentProofUrl = "https://res.cloudinary.com/dqxfeattc/image/upload/v1765390338/xacnhan_dlte0x.jpg";
        
        // Lấy danh sách customers và products
        List<User> customers = userRepository.findAll().stream()
                .filter(u -> u.getRole().getRoleName() == RoleType.CUSTOMER)
                .collect(Collectors.toList());
        
        List<Product> allProducts = productRepository.findAll();
        List<Voucher> activeVouchers = voucherRepository.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.ACTIVE)
                .collect(Collectors.toList());
        
        if (customers.isEmpty() || allProducts.isEmpty()) {
            log.warn("Không có customers hoặc products, bỏ qua tạo đơn hàng 3 tháng");
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeMonthsAgo = now.minusMonths(3);
        
        // Tạo 30 đơn hàng phân bố đều trong 3 tháng
        int ordersToCreate = 100;
        int createdCount = 0;
        Random random = new Random();
        
        for (int i = 0; i < ordersToCreate; i++) {
            // Chọn ngày ngẫu nhiên trong 3 tháng
            long daysBetween = ChronoUnit.DAYS.between(threeMonthsAgo, now);
            long randomDays = random.nextInt((int) daysBetween);
            LocalDateTime orderDate = threeMonthsAgo.plusDays(randomDays)
                    .plusHours(random.nextInt(24))
                    .plusMinutes(random.nextInt(60));
            
            // Chọn customer ngẫu nhiên
            User customer = customers.get(random.nextInt(customers.size()));
            
            // Chọn voucher ngẫu nhiên (50% có voucher, 50% không)
            Voucher voucher = null;
            if (!activeVouchers.isEmpty() && random.nextBoolean()) {
                voucher = activeVouchers.get(random.nextInt(activeVouchers.size()));
            }
            
            // Chọn 1-5 sản phẩm ngẫu nhiên
            int productCount = 1 + random.nextInt(5);
            List<Product> selectedProducts = new ArrayList<>();
            Set<Long> usedProductIds = new HashSet<>();
            
            for (int j = 0; j < productCount; j++) {
                Product product;
                int attempts = 0;
                do {
                    product = allProducts.get(random.nextInt(allProducts.size()));
                    attempts++;
                } while (usedProductIds.contains(product.getProductId()) && attempts < 10);
                
                if (!usedProductIds.contains(product.getProductId())) {
                    selectedProducts.add(product);
                    usedProductIds.add(product.getProductId());
                }
            }
            
            if (selectedProducts.isEmpty()) {
                continue;
            }
            
            // Tính tổng giá
            BigDecimal totalPrice = BigDecimal.ZERO;
            List<Object[]> orderDetails = new ArrayList<>();
            
            for (Product product : selectedProducts) {
                BigDecimal unitPrice = getActivePrice(product);
                if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                
                int quantity = 1 + random.nextInt(3); // 1-3 sản phẩm mỗi loại
                BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
                totalPrice = totalPrice.add(itemTotal);
                
                orderDetails.add(new Object[]{
                    product.getProductId(),
                    quantity,
                    unitPrice
                });
            }
            
            if (orderDetails.isEmpty() || totalPrice.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            
            // Áp dụng voucher nếu có
            if (voucher != null && totalPrice.compareTo(voucher.getMinimumOrderValue()) >= 0) {
                BigDecimal discount = BigDecimal.ZERO;
                if (voucher.getDiscountType() == VoucherType.FIXED_AMOUNT) {
                    discount = voucher.getValue();
                } else if (voucher.getDiscountType() == VoucherType.PERCENT) {
                    discount = totalPrice.multiply(voucher.getValue()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                }
                totalPrice = totalPrice.subtract(discount);
                if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
                    totalPrice = BigDecimal.ZERO;
                }
            }
            
            // Chọn loại đơn hàng ngẫu nhiên (COD hoặc ONLINE)
            OrderType orderType = random.nextBoolean() ? OrderType.COD : OrderType.ONLINE;
            
            // Tạo đơn hàng
            Order order = Order.builder()
                    .user(customer)
                    .orderDate(orderDate)
                    .status(OrderStatus.COMPLETED)
                    .orderType(orderType)
                    .recipientName(customer.getFullName())
                    .shippingAddress("123 Đường " + (i + 1) + ", Phường " + ((i % 10) + 1) + ", Quận " + ((i % 20) + 1) + ", TP. HCM")
                    .shippingPhone(customer.getPhoneNumber())
                    .totalPrice(totalPrice)
                    .voucher(voucher)
                    .packingProofUrl(packingProofUrl)
                    .deliveryProofUrl(deliveryProofUrl)
                    .paymentProofUrl(paymentProofUrl)
                    .build();
            
            Order savedOrder = orderRepository.save(order);
            
            // Tạo order details
            for (Object[] detailData : orderDetails) {
                Long productId = (Long) detailData[0];
                Integer quantity = (Integer) detailData[1];
                BigDecimal unitPrice = (BigDecimal) detailData[2];
                
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    OrderDetail detail = OrderDetail.builder()
                            .order(savedOrder)
                            .product(productOpt.get())
                            .quantity(quantity)
                            .unitPrice(unitPrice)
                            .build();
                    orderDetailRepository.save(detail);
                }
            }
            
            createdCount++;
        }
        
        log.info("Đã tạo {} đơn hàng trong 3 tháng gần đây", createdCount);
    }

    /**
     * Tạo đơn hàng bị hủy trong 3 tháng gần đây
     * Đơn hàng bị hủy không có proof URLs
     */
    private void createCancelledOrders() {
        log.info("Tạo đơn hàng bị hủy trong 3 tháng gần đây...");
        
        // Lấy danh sách customers và products
        List<User> customers = userRepository.findAll().stream()
                .filter(u -> u.getRole().getRoleName() == RoleType.CUSTOMER)
                .collect(Collectors.toList());
        
        List<Product> allProducts = productRepository.findAll();
        List<Voucher> activeVouchers = voucherRepository.findAll().stream()
                .filter(v -> v.getStatus() == VoucherStatus.ACTIVE)
                .collect(Collectors.toList());
        
        if (customers.isEmpty() || allProducts.isEmpty()) {
            log.warn("Không có customers hoặc products, bỏ qua tạo đơn hàng bị hủy");
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeMonthsAgo = now.minusMonths(3);
        
        // Tạo 20 đơn hàng bị hủy phân bố đều trong 3 tháng
        int ordersToCreate = 100;
        int createdCount = 0;
        Random random = new Random();
        
        for (int i = 0; i < ordersToCreate; i++) {
            // Chọn ngày ngẫu nhiên trong 3 tháng
            long daysBetween = ChronoUnit.DAYS.between(threeMonthsAgo, now);
            long randomDays = random.nextInt((int) daysBetween);
            LocalDateTime orderDate = threeMonthsAgo.plusDays(randomDays)
                    .plusHours(random.nextInt(24))
                    .plusMinutes(random.nextInt(60));
            
            // Chọn customer ngẫu nhiên
            User customer = customers.get(random.nextInt(customers.size()));
            
            // Chọn voucher ngẫu nhiên (30% có voucher, 70% không)
            Voucher voucher = null;
            if (!activeVouchers.isEmpty() && random.nextInt(10) < 3) {
                voucher = activeVouchers.get(random.nextInt(activeVouchers.size()));
            }
            
            // Chọn 1-4 sản phẩm ngẫu nhiên
            int productCount = 1 + random.nextInt(4);
            List<Product> selectedProducts = new ArrayList<>();
            Set<Long> usedProductIds = new HashSet<>();
            
            for (int j = 0; j < productCount; j++) {
                Product product;
                int attempts = 0;
                do {
                    product = allProducts.get(random.nextInt(allProducts.size()));
                    attempts++;
                } while (usedProductIds.contains(product.getProductId()) && attempts < 10);
                
                if (!usedProductIds.contains(product.getProductId())) {
                    selectedProducts.add(product);
                    usedProductIds.add(product.getProductId());
                }
            }
            
            if (selectedProducts.isEmpty()) {
                continue;
            }
            
            // Tính tổng giá
            BigDecimal totalPrice = BigDecimal.ZERO;
            List<Object[]> orderDetails = new ArrayList<>();
            
            for (Product product : selectedProducts) {
                BigDecimal unitPrice = getActivePrice(product);
                if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                
                int quantity = 1 + random.nextInt(3); // 1-3 sản phẩm mỗi loại
                BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
                totalPrice = totalPrice.add(itemTotal);
                
                orderDetails.add(new Object[]{
                    product.getProductId(),
                    quantity,
                    unitPrice
                });
            }
            
            if (orderDetails.isEmpty() || totalPrice.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            
            // Áp dụng voucher nếu có
            if (voucher != null && totalPrice.compareTo(voucher.getMinimumOrderValue()) >= 0) {
                BigDecimal discount = BigDecimal.ZERO;
                if (voucher.getDiscountType() == VoucherType.FIXED_AMOUNT) {
                    discount = voucher.getValue();
                } else if (voucher.getDiscountType() == VoucherType.PERCENT) {
                    discount = totalPrice.multiply(voucher.getValue()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                }
                totalPrice = totalPrice.subtract(discount);
                if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
                    totalPrice = BigDecimal.ZERO;
                }
            }
            
            // Chọn loại đơn hàng ngẫu nhiên (COD hoặc ONLINE)
            OrderType orderType = random.nextBoolean() ? OrderType.COD : OrderType.ONLINE;
            
            // Tạo đơn hàng bị hủy (không có proof URLs)
            Order order = Order.builder()
                    .user(customer)
                    .orderDate(orderDate)
                    .status(OrderStatus.CANCELLED)
                    .orderType(orderType)
                    .recipientName(customer.getFullName())
                    .shippingAddress("123 Đường " + (i + 100) + ", Phường " + ((i % 10) + 1) + ", Quận " + ((i % 20) + 1) + ", TP. HCM")
                    .shippingPhone(customer.getPhoneNumber())
                    .totalPrice(totalPrice)
                    .voucher(voucher)
                    .packingProofUrl(null)
                    .deliveryProofUrl(null)
                    .paymentProofUrl(null)
                    .build();
            
            Order savedOrder = orderRepository.save(order);
            
            // Tạo order details
            for (Object[] detailData : orderDetails) {
                Long productId = (Long) detailData[0];
                Integer quantity = (Integer) detailData[1];
                BigDecimal unitPrice = (BigDecimal) detailData[2];
                
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    OrderDetail detail = OrderDetail.builder()
                            .order(savedOrder)
                            .product(productOpt.get())
                            .quantity(quantity)
                            .unitPrice(unitPrice)
                            .build();
                    orderDetailRepository.save(detail);
                }
            }
            
            createdCount++;
        }
        
        log.info("Đã tạo {} đơn hàng bị hủy trong 3 tháng gần đây", createdCount);
    }

    /**
     * Tạo import slips dựa trên dữ liệu từ db.sql
     * Tất cả import slips sẽ có trạng thái CREATED
     */
    private void createImportSlips() {
        log.info("Tạo import slips dựa trên db.sql...");
        
        // Lấy các entities cần thiết
        Optional<User> admin1Opt = userRepository.findById(1L);
        Optional<User> admin2Opt = userRepository.findById(2L);
        Optional<Supplier> supplier2Opt = supplierRepository.findById(2L);
        Optional<Supplier> supplier3Opt = supplierRepository.findById(3L);
        
        if (admin1Opt.isEmpty() || admin2Opt.isEmpty() || 
            supplier2Opt.isEmpty() || supplier3Opt.isEmpty()) {
            log.warn("Không tìm thấy admin hoặc supplier, bỏ qua tạo import slips");
            return;
        }
        
        User admin1 = admin1Opt.get();
        User admin2 = admin2Opt.get();
        Supplier supplier2 = supplier2Opt.get();
        Supplier supplier3 = supplier3Opt.get();
        
        // Import Slip 1: total_price=207830000, admin=2, supplier=3, import_date='2025-11-30', status=CREATED
        createImportSlipWithDetails(admin2, supplier3, 
                LocalDateTime.of(2025, 11, 30, 20, 3, 1), 
                new BigDecimal("207830000"),
                SlipStatus.CREATED,
                new Object[][]{
                    {31L, new BigDecimal("2023000"), 20, null, null},
                    {22L, new BigDecimal("2233000"), 24, null, null},
                    {14L, new BigDecimal("3633000"), 10, null, null},
                    {22L, new BigDecimal("2233000"), 22, null, null},
                    {24L, new BigDecimal("2023000"), 14, null, null}
                });
        
        // Import Slip 2: total_price=140266000, admin=1, supplier=3, import_date='2025-10-09', status=CREATED
        createImportSlipWithDetails(admin1, supplier3,
                LocalDateTime.of(2025, 10, 9, 20, 3, 2),
                new BigDecimal("140266000"),
                SlipStatus.CREATED,
                new Object[][]{
                    {39L, new BigDecimal("1883000"), 22, null, null},
                    {32L, new BigDecimal("1015000"), 11, null, null},
                    {16L, new BigDecimal("5103000"), 15, null, null},
                    {38L, new BigDecimal("1113000"), 10, null, null}
                });
        
        // Import Slip 3: total_price=250033000, admin=2, supplier=2, import_date='2025-11-10', status=CREATED
        createImportSlipWithDetails(admin2, supplier2,
                LocalDateTime.of(2025, 11, 10, 20, 3, 2),
                new BigDecimal("250033000"),
                SlipStatus.CREATED,
                new Object[][]{
                    {5L, new BigDecimal("11053000"), 12, null, null},
                    {33L, new BigDecimal("2233000"), 14, null, null},
                    {12L, new BigDecimal("3745000"), 23, null, null}
                });
        
        // Import Slip 4: total_price=128177000, admin=2, supplier=3, import_date='2025-11-21', status=CREATED
        createImportSlipWithDetails(admin2, supplier3,
                LocalDateTime.of(2025, 11, 21, 20, 3, 2),
                new BigDecimal("128177000"),
                SlipStatus.CREATED,
                new Object[][]{
                    {16L, new BigDecimal("5103000"), 16, null, null},
                    {24L, new BigDecimal("2023000"), 16, null, null},
                    {24L, new BigDecimal("2023000"), 7, null, null}
                });
        
        // Import Slip 5: total_price=331121000, admin=1, supplier=3, import_date='2025-11-30', status=CREATED
        createImportSlipWithDetails(admin1, supplier3,
                LocalDateTime.of(2025, 11, 30, 20, 3, 2),
                new BigDecimal("331121000"),
                SlipStatus.CREATED,
                new Object[][]{
                    {41L, new BigDecimal("6293000"), 18, null, null},
                    {9L, new BigDecimal("5943000"), 24, null, null},
                    {31L, new BigDecimal("2023000"), 14, null, null},
                    {22L, new BigDecimal("2233000"), 21, null, null}
                });
        
        // Import Slip 6: total_price=60690000, admin=1, supplier=3, import_date='2025-10-25', status=CONFIRMED_FULL
        createImportSlipWithDetails(admin1, supplier3,
                LocalDateTime.of(2025, 10, 25, 20, 3, 2),
                new BigDecimal("60690000"),
                SlipStatus.CONFIRMED_FULL,
                new Object[][]{
                    {24L, new BigDecimal("2023000"), 17, 17, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765116075/ahskr91kot0yivp38vx8.jpg"},
                    {31L, new BigDecimal("2023000"), 13, 13, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765116078/y3zacnuf2mdthv3lxr4e.jpg"}
                });
        
        // Import Slip 7: total_price=302967000, admin=1, supplier=3, import_date='2025-11-04', status=CONFIRMED_PARTIAL
        createImportSlipWithDetails(admin1, supplier3,
                LocalDateTime.of(2025, 11, 4, 20, 3, 2),
                new BigDecimal("302967000"),
                SlipStatus.CONFIRMED_PARTIAL,
                new Object[][]{
                    {18L, new BigDecimal("3423000"), 17, 17, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765113977/krzhwemfptfouomtfemd.jpg"},
                    {11L, new BigDecimal("3423000"), 15, 1, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765113980/k9i5nsskzypdljdemdn9.jpg"},
                    {49L, new BigDecimal("5943000"), 17, 17, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765113982/mudtp4ul32ii9w1pujwl.jpg"},
                    {4L, new BigDecimal("6923000"), 6, 1, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765113985/lpbnel2uejr9qpkhj9jw.jpg"},
                    {14L, new BigDecimal("3633000"), 14, 1, "https://res.cloudinary.com/dqxfeattc/image/upload/v1765113987/ejkkro7pyf9enpzwufn6.jpg"}
                });
        
        log.info("Đã tạo 7 import slips");
    }

    /**
     * Tạo phiếu nhập trong 3 tháng gần đây
     * Mỗi tuần có 1 phiếu nhập, trạng thái COMPLETED hoặc CANCELLED
     * evidence_image_url mặc định cho tất cả ImportSlipDetail
     */
    private void createImportSlipsForLast3Months() {
        log.info("Tạo phiếu nhập trong 3 tháng gần đây...");
        
        // URL ảnh mặc định
        String defaultEvidenceImageUrl = "https://res.cloudinary.com/dqxfeattc/image/upload/v1765374968/kumqjsq3eecpaaglcuzv.jpg";
        
        // Lấy admin và suppliers
        List<User> admins = userRepository.findAll().stream()
                .filter(u -> u.getRole().getRoleName() == RoleType.ADMIN)
                .collect(Collectors.toList());
        List<Supplier> suppliers = supplierRepository.findAll();
        List<Product> allProducts = productRepository.findAll();
        
        if (admins.isEmpty() || suppliers.isEmpty() || allProducts.isEmpty()) {
            log.warn("Không có admin, supplier hoặc products, bỏ qua tạo phiếu nhập 3 tháng");
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeMonthsAgo = now.minusMonths(3);
        
        // Tính số tuần trong 3 tháng (khoảng 12-13 tuần)
        long weeksBetween = ChronoUnit.WEEKS.between(threeMonthsAgo, now);
        int importSlipsToCreate = (int) weeksBetween;
        
        int createdCount = 0;
        Random random = new Random();
        
        // Tạo phiếu nhập cho mỗi tuần
        for (int week = 0; week < importSlipsToCreate; week++) {
            // Tính ngày import (mỗi tuần 1 phiếu)
            LocalDateTime importDate = threeMonthsAgo.plusWeeks(week)
                    .plusDays(random.nextInt(7)) // Ngẫu nhiên trong tuần
                    .plusHours(random.nextInt(24))
                    .plusMinutes(random.nextInt(60));
            
            // Chọn admin và supplier ngẫu nhiên
            User admin = admins.get(random.nextInt(admins.size()));
            Supplier supplier = suppliers.get(random.nextInt(suppliers.size()));
            
            // Chọn trạng thái ngẫu nhiên: COMPLETED hoặc CANCELLED
            SlipStatus status = random.nextBoolean() ? SlipStatus.COMPLETED : SlipStatus.CANCELLED;
            
            // Chọn 2-5 sản phẩm ngẫu nhiên
            int productCount = 2 + random.nextInt(4);
            List<Product> selectedProducts = new ArrayList<>();
            Set<Long> usedProductIds = new HashSet<>();
            
            for (int i = 0; i < productCount; i++) {
                Product product;
                int attempts = 0;
                do {
                    product = allProducts.get(random.nextInt(allProducts.size()));
                    attempts++;
                } while (usedProductIds.contains(product.getProductId()) && attempts < 10);
                
                if (!usedProductIds.contains(product.getProductId())) {
                    selectedProducts.add(product);
                    usedProductIds.add(product.getProductId());
                }
            }
            
            if (selectedProducts.isEmpty()) {
                continue;
            }
            
            // Tính tổng giá và tạo details
            BigDecimal totalPrice = BigDecimal.ZERO;
            List<Object[]> detailsData = new ArrayList<>();
            
            for (Product product : selectedProducts) {
                // Import price thường thấp hơn giá bán (70-90% giá bán)
                BigDecimal sellingPrice = getActivePrice(product);
                if (sellingPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                
                // Tính import price (70-90% giá bán)
                double discountRate = 0.7 + (random.nextDouble() * 0.2); // 0.7 - 0.9
                BigDecimal importPrice = sellingPrice.multiply(BigDecimal.valueOf(discountRate))
                        .setScale(0, RoundingMode.HALF_UP);
                
                // Số lượng ngẫu nhiên 5-30
                int quantity = 5 + random.nextInt(26);
                
                // Nếu status là COMPLETED, actualQuantity = quantity
                // Nếu status là CANCELLED, actualQuantity có thể null hoặc nhỏ hơn quantity
                Integer actualQuantity = null;
                if (status == SlipStatus.COMPLETED) {
                    actualQuantity = quantity;
                } else if (status == SlipStatus.CANCELLED && random.nextBoolean()) {
                    // Có thể có actualQuantity nhưng nhỏ hơn quantity (đã xác nhận thiếu)
                    actualQuantity = quantity - random.nextInt(quantity / 2 + 1);
                }
                
                BigDecimal itemTotal = importPrice.multiply(BigDecimal.valueOf(quantity));
                totalPrice = totalPrice.add(itemTotal);
                
                detailsData.add(new Object[]{
                    product.getProductId(),
                    importPrice,
                    quantity,
                    actualQuantity,
                    defaultEvidenceImageUrl
                });
            }
            
            if (detailsData.isEmpty() || totalPrice.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            
            // Tạo import slip
            ImportSlip slip = ImportSlip.builder()
                    .admin(admin)
                    .supplier(supplier)
                    .importDate(importDate)
                    .status(status)
                    .totalPrice(totalPrice)
                    .build();
            
            ImportSlip savedSlip = importSlipRepository.save(slip);
            
            // Tạo import slip details
            for (Object[] detailData : detailsData) {
                Long productId = (Long) detailData[0];
                BigDecimal importPrice = (BigDecimal) detailData[1];
                Integer quantity = (Integer) detailData[2];
                Integer actualQuantity = (Integer) detailData[3];
                String evidenceImageUrl = (String) detailData[4];
                
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    ImportSlipDetail detail = ImportSlipDetail.builder()
                            .importSlip(savedSlip)
                            .product(productOpt.get())
                            .quantity(quantity)
                            .importPrice(importPrice)
                            .actualQuantity(actualQuantity)
                            .evidenceImageUrl(evidenceImageUrl)
                            .build();
                    importSlipDetailRepository.save(detail);
                } else {
                    log.warn("Không tìm thấy product với ID: {}", productId);
                }
            }
            
            // Nếu status là COMPLETED, cộng tồn kho
            if (status == SlipStatus.COMPLETED) {
                for (Object[] detailData : detailsData) {
                    Long productId = (Long) detailData[0];
                    Integer actualQuantity = (Integer) detailData[3];
                    if (actualQuantity != null) {
                        Optional<Product> productOpt = productRepository.findById(productId);
                        productOpt.ifPresent(product -> {
                            product.setStockQuantity(product.getStockQuantity() + actualQuantity);
                            productRepository.save(product);
                        });
                    }
                }
            }
            
            createdCount++;
        }
        
        log.info("Đã tạo {} phiếu nhập trong 3 tháng gần đây", createdCount);
    }
    
    /**
     * Helper method để tạo ImportSlip với các details
     * Kiểm tra xem import slip đã tồn tại chưa dựa trên admin, supplier, importDate và totalPrice
     * detailsData format: {productId, importPrice, quantity, actualQuantity, evidenceImageUrl}
     */
    private void createImportSlipWithDetails(User admin, Supplier supplier, 
                                           LocalDateTime importDate, BigDecimal totalPrice,
                                           SlipStatus status,
                                           Object[][] detailsData) {
        // Kiểm tra xem import slip đã tồn tại chưa (dựa trên admin, supplier, importDate, totalPrice)
        boolean exists = importSlipRepository.findAll().stream()
                .anyMatch(slip -> slip.getAdmin().getUserId().equals(admin.getUserId()) &&
                                 slip.getSupplier().getSupplierId().equals(supplier.getSupplierId()) &&
                                 slip.getImportDate().equals(importDate) &&
                                 slip.getTotalPrice().compareTo(totalPrice) == 0);
        
        if (exists) {
            log.debug("Import slip đã tồn tại (admin={}, supplier={}, date={}, total={}), bỏ qua", 
                    admin.getUserId(), supplier.getSupplierId(), importDate, totalPrice);
            return;
        }
        
        ImportSlip slip = ImportSlip.builder()
                .admin(admin)
                .supplier(supplier)
                .importDate(importDate)
                .status(status)
                .totalPrice(totalPrice)
                .build();
        
        ImportSlip savedSlip = importSlipRepository.save(slip);
        
        // Tạo import slip details
        for (Object[] detailData : detailsData) {
            Long productId = (Long) detailData[0];
            BigDecimal importPrice = (BigDecimal) detailData[1];
            Integer quantity = (Integer) detailData[2];
            Integer actualQuantity = (Integer) detailData[3]; // Có thể null
            String evidenceImageUrl = (String) detailData[4]; // Có thể null
            
            Optional<Product> productOpt = productRepository.findById(productId);
            if (productOpt.isPresent()) {
                ImportSlipDetail detail = ImportSlipDetail.builder()
                        .importSlip(savedSlip)
                        .product(productOpt.get())
                        .quantity(quantity)
                        .importPrice(importPrice)
                        .actualQuantity(actualQuantity)
                        .evidenceImageUrl(evidenceImageUrl)
                        .build();
                importSlipDetailRepository.save(detail);
            } else {
                log.warn("Không tìm thấy product với ID: {}", productId);
            }
        }
        
        log.debug("Đã tạo import slip với {} details, status={}", detailsData.length, status);
    }

    /**
     * Helper method để tạo voucher với đầy đủ tham số
     */
    private void createVoucherIfNotFound(String code, VoucherType type, BigDecimal value, 
                                         BigDecimal minOrder, int limit, LocalDateTime startDate,
                                         LocalDateTime endDate, VoucherStatus status, int usageCount) {
        if (voucherRepository.findByCode(code).isEmpty()) {
            Voucher voucher = Voucher.builder()
                    .code(code)
                    .discountType(type)
                    .value(value)
                    .minimumOrderValue(minOrder)
                    .usageLimit(limit)
                    .usageCount(usageCount)
                    .startDate(startDate)
                    .endDate(endDate)
                    .status(status)
                    .build();
            voucherRepository.save(voucher);
            log.info("Tạo mới voucher: {}", code);
        }
    }
}