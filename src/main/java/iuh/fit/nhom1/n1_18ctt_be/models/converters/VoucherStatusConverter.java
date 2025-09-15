package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VoucherStatusConverter extends EnumCodeConverter<VoucherStatus> {
    public VoucherStatusConverter() {
        super(VoucherStatus.class);
    }
}
