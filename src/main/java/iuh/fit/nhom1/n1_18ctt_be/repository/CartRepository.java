package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Cart;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUser(User user);
}