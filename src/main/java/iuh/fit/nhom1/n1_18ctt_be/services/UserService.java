package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.User;

import java.util.List;
import java.util.Optional;

public interface UserService {
    Optional<User> findByEmail(String email);

    List<User> findAllUsers();
    
    /**
     * Tìm hoặc tạo guest user dựa trên số điện thoại
     * Nếu user đã tồn tại với số điện thoại này và chưa có password, cập nhật thông tin
     * Nếu chưa tồn tại, tạo mới guest user (không có password)
     * @param phoneNumber Số điện thoại (bắt buộc)
     * @param fullName Tên đầy đủ (optional, mặc định = phoneNumber nếu null)
     * @param email Email (optional, mặc định = phoneNumber@email.com nếu null)
     * @param address Địa chỉ (optional)
     * @return User đã được tạo hoặc cập nhật
     */
    User findOrCreateGuestUser(String phoneNumber, String fullName, String email, String address);
}