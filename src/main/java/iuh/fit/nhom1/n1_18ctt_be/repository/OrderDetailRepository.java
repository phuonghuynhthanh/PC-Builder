package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.OrderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderDetailRepository extends JpaRepository<OrderDetail, Long> {
}