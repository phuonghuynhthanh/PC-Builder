package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import java.util.List;

public interface PromotionService {
    List<Voucher> findAllVouchers();
}