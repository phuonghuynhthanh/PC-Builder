package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfig;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfigDetail;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HotPCConfigDetailRepository extends JpaRepository<HotPCConfigDetail, Long> {
    Optional<HotPCConfigDetail> findByHotPCConfigAndProduct(HotPCConfig config, Product product);
}