package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Thử tìm bằng email trước
        Optional<User> userByEmail = userRepository.findByEmail(username);
        if (userByEmail.isPresent()) {
            return userByEmail.get();
        }
        
        // Nếu không tìm thấy bằng email, thử tìm bằng số điện thoại
        Optional<User> userByPhone = userRepository.findByPhoneNumber(username);
        if (userByPhone.isPresent()) {
            return userByPhone.get();
        }
        
        // Nếu không tìm thấy bằng cả hai cách, ném exception
        throw new UsernameNotFoundException("Không tìm thấy người dùng với email hoặc số điện thoại: " + username);
    }
}