package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.Role;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.RoleRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    
    // Marker để đánh dấu guest user chưa có password
    private static final String GUEST_USER_PASSWORD_MARKER = "GUEST_USER_NO_PASSWORD";
    
    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }
    
    @Override
    @Transactional
    public User findOrCreateGuestUser(String phoneNumber, String fullName, String email, String address) {
        // Tìm user theo số điện thoại
        Optional<User> existingUserOpt = userRepository.findByPhoneNumber(phoneNumber);
        
        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            
            // Kiểm tra nếu user này là guest user (chưa có password thật)
            // Guest user có passwordHash = GUEST_USER_PASSWORD_MARKER hoặc email = phoneNumber@email.com
            boolean isGuestUser = GUEST_USER_PASSWORD_MARKER.equals(existingUser.getPasswordHash()) 
                    || (existingUser.getEmail() != null && existingUser.getEmail().endsWith("@email.com"));
            
            if (isGuestUser) {
                // Cập nhật thông tin guest user
                if (fullName != null && !fullName.trim().isEmpty()) {
                    existingUser.setFullName(fullName);
                } else if (existingUser.getFullName() == null || existingUser.getFullName().trim().isEmpty()) {
                    existingUser.setFullName(phoneNumber);
                }
                
                if (email != null && !email.trim().isEmpty()) {
                    // Kiểm tra email có trùng với user khác không
                    Optional<User> emailUser = userRepository.findByEmail(email);
                    if (emailUser.isEmpty() || emailUser.get().getUserId().equals(existingUser.getUserId())) {
                        existingUser.setEmail(email);
                    }
                } else if (existingUser.getEmail() == null || existingUser.getEmail().trim().isEmpty() 
                        || existingUser.getEmail().endsWith("@email.com")) {
                    // Chỉ cập nhật email mặc định nếu chưa có hoặc là email mặc định
                    existingUser.setEmail(phoneNumber + "@email.com");
                }
                
                if (address != null && !address.trim().isEmpty()) {
                    existingUser.setAddress(address);
                }
                
                // Đảm bảo passwordHash vẫn là marker
                existingUser.setPasswordHash(GUEST_USER_PASSWORD_MARKER);
                
                return userRepository.save(existingUser);
            } else {
                // User đã có password, chỉ cập nhật address nếu có
                if (address != null && !address.trim().isEmpty()) {
                    existingUser.setAddress(address);
                    return userRepository.save(existingUser);
                }
                return existingUser;
            }
        } else {
            // Tạo mới guest user
            // Lấy role CUSTOMER
            Optional<Role> customerRoleOpt = roleRepository.findByRoleName(RoleType.CUSTOMER);
            if (customerRoleOpt.isEmpty()) {
                throw new IllegalStateException("Không tìm thấy role CUSTOMER trong hệ thống");
            }
            
            // Xử lý fullName: nếu null hoặc empty, dùng phoneNumber
            String finalFullName = (fullName != null && !fullName.trim().isEmpty()) ? fullName : phoneNumber;
            
            // Xử lý email: nếu null hoặc empty, dùng phoneNumber@email.com
            String finalEmail = (email != null && !email.trim().isEmpty()) ? email : (phoneNumber + "@email.com");
            
            // Kiểm tra email có trùng không
            Optional<User> emailUser = userRepository.findByEmail(finalEmail);
            if (emailUser.isPresent()) {
                // Nếu email trùng, thêm số vào cuối
                int counter = 1;
                String baseEmail = finalEmail.contains("@") ? finalEmail.split("@")[0] : finalEmail;
                while (userRepository.findByEmail(baseEmail + counter + "@email.com").isPresent()) {
                    counter++;
                }
                finalEmail = baseEmail + counter + "@email.com";
            }
            
            User guestUser = User.builder()
                    .phoneNumber(phoneNumber)
                    .fullName(finalFullName)
                    .email(finalEmail)
                    .passwordHash(GUEST_USER_PASSWORD_MARKER) // Marker để đánh dấu chưa có password
                    .address(address)
                    .role(customerRoleOpt.get())
                    .status(UserStatus.ACTIVE)
                    .build();
            
            return userRepository.save(guestUser);
        }
    }
    
    /**
     * Kiểm tra xem user có phải là guest user (chưa có password) không
     */
    public static boolean isGuestUser(User user) {
        return user != null && GUEST_USER_PASSWORD_MARKER.equals(user.getPasswordHash());
    }
}