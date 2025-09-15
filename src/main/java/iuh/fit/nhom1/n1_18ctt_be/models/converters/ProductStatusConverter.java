package iuh.fit.nhom1.n1_18ctt_be.models.converters;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class ProductStatusConverter extends EnumCodeConverter<ProductStatus> {
    public ProductStatusConverter() {
        super(ProductStatus.class);
    }
}
