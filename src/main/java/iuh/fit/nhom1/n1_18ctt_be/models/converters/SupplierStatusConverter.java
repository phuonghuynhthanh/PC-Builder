package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.SupplierStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SupplierStatusConverter extends EnumCodeConverter<SupplierStatus> {
    public SupplierStatusConverter() {
        super(SupplierStatus.class);
    }
}
