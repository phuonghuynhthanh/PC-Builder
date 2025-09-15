package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherType;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VoucherTypeConverter extends EnumCodeConverter<VoucherType> {
    public VoucherTypeConverter() {
        super(VoucherType.class);
    }
}
