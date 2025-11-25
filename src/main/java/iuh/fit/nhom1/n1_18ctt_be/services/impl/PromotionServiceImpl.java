package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import iuh.fit.nhom1.n1_18ctt_be.repository.VoucherRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.PromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PromotionServiceImpl implements PromotionService {

    private final VoucherRepository voucherRepository;

    @Override
    public List<Voucher> findAllVouchers() {
        return voucherRepository.findAll();
    }
}